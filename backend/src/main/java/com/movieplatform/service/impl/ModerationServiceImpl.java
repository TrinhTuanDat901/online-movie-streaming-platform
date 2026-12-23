package com.movieplatform.service.impl;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.Comment;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CommentStatus;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.RoleType;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.CommentRepository;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.ModerationService;
import com.movieplatform.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class ModerationServiceImpl implements ModerationService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final RatingService ratingService;
    private final AuditLogService auditLogService;
    private final CursorCodec cursorCodec;

    private static final String MODERATION_SORT_KEY = "created";

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<OperationsResponses.CommentModerationResponse> listModerationQueue(
            CommentStatus status, String keyword, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, MODERATION_SORT_KEY);
        LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
        UUID cursorId = payload != null ? payload.id() : null;
        String kw = keyword != null ? keyword.trim() : "";

        List<Comment> fetched = (dir == CursorDirection.PREV && payload != null)
                ? commentRepository.searchModerationKeysetPrev(status, kw, cursorAt, cursorId, Limit.of(pageSize + 1))
                : commentRepository.searchModerationKeysetNext(status, kw, cursorAt, cursorId, Limit.of(pageSize + 1));

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, MODERATION_SORT_KEY,
                Comment::getCreatedAt, Comment::getId,
                c -> OperationsResponses.CommentModerationResponse.builder()
                        .id(c.getId())
                        .filmId(c.getFilm().getId())
                        .filmTitle(c.getFilm().getViTitle())
                        .filmSlug(c.getFilm().getSlug())
                        .authorId(c.getUser().getId())
                        .authorName(c.getUser().getFullName())
                        .authorEmail(c.getUser().getEmail())
                        .authorIsMuted(c.getUser().isCurrentlyMuted())
                        .authorMutedUntil(c.getUser().getMutedUntil())
                        .content(c.getContent())
                        .hasSpoiler(c.getHasSpoiler())
                        .status(c.getStatus())
                        .createdAt(c.getCreatedAt())
                        .build()
        );
    }

    @Override
    @Transactional
    public EngagementResponses.CommentResponse moderateComment(
            UUID commentId, DomainRequests.ModerationActionRequest req, UUID staffId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
        String action = req.getAction().trim().toUpperCase(Locale.ROOT);
        String reason = req.getReason() != null ? req.getReason().trim() : "";

        switch (action) {
            case "APPROVE" -> {
                comment.setStatus(CommentStatus.PUBLISHED);
                if (reason.isBlank()) reason = "Duyệt bình luận hợp lệ";
            }
            case "MARK_SPOILER" -> {
                comment.markSpoiler();
                if (comment.getStatus() == CommentStatus.FLAGGED) comment.setStatus(CommentStatus.PUBLISHED);
                if (reason.isBlank()) reason = "Đánh dấu nội dung tiết lộ cốt truyện (Spoiler)";
            }
            case "HIDE" -> {
                validateMandatoryReason(reason);
                comment.hide();
            }
            case "DELETE" -> {
                validateMandatoryReason(reason);
                comment.setStatus(CommentStatus.DELETED);
            }
            case "RESTORE" -> {
                validateMandatoryReason(reason);
                comment.restore();
            }
            default -> throw new AppException(ErrorCode.INVALID_KEY, "Hành động kiểm duyệt không hợp lệ: " + action);
        }

        Comment saved = commentRepository.save(comment);
        if (Boolean.TRUE.equals(req.getRemoveLinkedRating())) {
            ratingService.deleteUserRating(comment.getUser().getId(), comment.getFilm().getId());
        }
        auditLogService.record(staffId, "MODERATE_COMMENT_" + action, "COMMENT", saved.getId(), reason);

        return EngagementResponses.CommentResponse.builder()
                .id(saved.getId())
                .filmId(saved.getFilm().getId())
                .filmTitle(saved.getFilm().getViTitle())
                .authorId(saved.getUser().getId())
                .authorName(saved.getUser().getFullName())
                .content(saved.getContent())
                .hasSpoiler(saved.getHasSpoiler())
                .status(saved.getStatus())
                .createdAt(saved.getCreatedAt())
                .replies(List.of())
                .build();
    }

    @Override
    @Transactional
    public void muteOrUnmuteCustomer(UUID userId, DomainRequests.MuteCustomerRequest req, UUID staffId) {
        validateMandatoryReason(req.getReason());
        User target = userRepository.findById(userId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (target.getRole() == RoleType.STAFF) {
            throw new AppException(ErrorCode.CANNOT_MODIFY_STAFF);
        }

        if (Boolean.TRUE.equals(req.getUnmute())) {
            target.unmute();
            userRepository.save(target);
            auditLogService.record(staffId, "UNMUTE_CUSTOMER", "USER", userId, req.getReason().trim());
        } else {
            LocalDateTime until = req.getMutedUntil() != null ? req.getMutedUntil() : LocalDateTime.now().plusDays(7);
            target.mute(until);
            userRepository.save(target);
            auditLogService.record(staffId, "MUTE_CUSTOMER", "USER", userId, req.getReason().trim());
        }
    }

    private void validateMandatoryReason(String reason) {
        if (reason == null || reason.trim().length() < 5 || reason.trim().length() > 1000) {
            throw new AppException(ErrorCode.REASON_REQUIRED);
        }
    }
}
