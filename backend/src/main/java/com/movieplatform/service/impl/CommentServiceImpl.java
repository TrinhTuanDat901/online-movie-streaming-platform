package com.movieplatform.service.impl;

import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.Comment;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CommentStatus;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.*;
import com.movieplatform.service.CommentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CommentServiceImpl implements CommentService {

    private final CommentRepository commentRepository;
    private final UserRepository userRepository;
    private final FilmRepository filmRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final RedisCacheClient redisCacheClient;
    private final CursorCodec cursorCodec;

    private static final String COMMENT_SORT_KEY = "created";
    private static final List<CommentStatus> VISIBLE_STATUSES = List.of(CommentStatus.PUBLISHED, CommentStatus.FLAGGED);

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<EngagementResponses.CommentResponse> listComments(
            UUID filmId, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, COMMENT_SORT_KEY);
        LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
        UUID cursorId = payload != null ? payload.id() : null;

        List<Comment> fetched = (dir == CursorDirection.PREV && payload != null)
                ? commentRepository.findFilmCommentsKeysetPrev(filmId, VISIBLE_STATUSES, cursorAt, cursorId, Limit.of(pageSize + 1))
                : commentRepository.findFilmCommentsKeysetNext(filmId, VISIBLE_STATUSES, cursorAt, cursorId, Limit.of(pageSize + 1));

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, COMMENT_SORT_KEY,
                Comment::getCreatedAt, Comment::getId, this::mapWithReplies
        );
    }

    @Override
    @Transactional
    public EngagementResponses.CommentResponse postComment(UUID userId, UUID filmId, DomainRequests.CommentRequest req) {
        return createCommentInternal(userId, filmId, null, req);
    }

    @Override
    @Transactional
    public EngagementResponses.CommentResponse replyComment(UUID userId, UUID filmId, UUID parentId, DomainRequests.CommentRequest req) {
        Comment parent = commentRepository.findById(parentId)
                .filter(c -> c.getFilm().getId().equals(filmId))
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
        return createCommentInternal(userId, filmId, parent, req);
    }

    @Override
    @Transactional
    public void flagComment(UUID commentId) {
        Comment comment = commentRepository.findById(commentId)
                .orElseThrow(() -> new AppException(ErrorCode.COMMENT_NOT_FOUND));
        if (comment.getStatus() == CommentStatus.PUBLISHED) {
            comment.setStatus(CommentStatus.FLAGGED);
            commentRepository.save(comment);
        }
    }

    private EngagementResponses.CommentResponse createCommentInternal(
            UUID userId, UUID filmId, Comment parent, DomainRequests.CommentRequest req) {
        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (user.isCurrentlyMuted()) {
            throw new AppException(ErrorCode.USER_MUTED,
                    "Tài khoản của bạn đang bị tạm khóa bình luận" +
                            (user.getMutedUntil() != null ? (" đến " + user.getMutedUntil()) : ""));
        }

        int maxCount = getIntSetting("comment_rate_limit_count", 5);
        long windowSec = getIntSetting("comment_rate_limit_window_sec", 60);
        if (redisCacheClient.isCommentRateLimited(userId, maxCount, windowSec)) {
            throw new AppException(ErrorCode.COMMENT_RATE_LIMITED);
        }

        int maxLength = getIntSetting("comment_max_length", 1000);
        String sanitized = sanitizeContent(req.getContent());
        if (sanitized.isEmpty() || sanitized.length() > maxLength) {
            throw new AppException(ErrorCode.INVALID_KEY, "Nội dung bình luận phải từ 1 đến " + maxLength + " ký tự");
        }

        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        Comment comment = Comment.builder()
                .user(user)
                .film(film)
                .parentComment(parent)
                .content(sanitized)
                .hasSpoiler(Boolean.TRUE.equals(req.getHasSpoiler()))
                .status(CommentStatus.PUBLISHED)
                .build();
        Comment saved = commentRepository.save(comment);
        redisCacheClient.incrementCommentCounter(userId, windowSec);
        return mapSingle(saved, List.of());
    }

    private EngagementResponses.CommentResponse mapWithReplies(Comment root) {
        List<EngagementResponses.CommentResponse> replies = commentRepository
                .findByParentCommentIdAndStatusInOrderByCreatedAtAsc(root.getId(), VISIBLE_STATUSES)
                .stream()
                .map(r -> mapSingle(r, List.of()))
                .toList();
        return mapSingle(root, replies);
    }

    private EngagementResponses.CommentResponse mapSingle(Comment c, List<EngagementResponses.CommentResponse> replies) {
        return EngagementResponses.CommentResponse.builder()
                .id(c.getId())
                .filmId(c.getFilm().getId())
                .filmTitle(c.getFilm().getViTitle())
                .parentCommentId(c.getParentComment() != null ? c.getParentComment().getId() : null)
                .authorId(c.getUser().getId())
                .authorName(c.getUser().getFullName())
                .authorAvatarUrl(c.getUser().getAvatarUrl())
                .authorRole(c.getUser().getRole().name())
                .content(c.getContent())
                .hasSpoiler(c.getHasSpoiler())
                .status(c.getStatus())
                .createdAt(c.getCreatedAt())
                .replies(replies)
                .build();
    }

    private String sanitizeContent(String raw) {
        if (raw == null) return "";
        return raw.replaceAll("(?i)<script[^>]*>.*?</script>", "")
                .replaceAll("<[^>]*>", "")
                .trim();
    }

    private int getIntSetting(String key, int fallback) {
        return systemSettingRepository.findBySettingKey(key)
                .map(s -> {
                    try { return Integer.parseInt(s.getSettingValue().trim()); }
                    catch (NumberFormatException e) { return fallback; }
                }).orElse(fallback);
    }
}
