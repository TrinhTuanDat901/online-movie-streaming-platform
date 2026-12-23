package com.movieplatform.service.impl;

import com.movieplatform.client.ObjectStorageClient;
import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.Comment;
import com.movieplatform.entity.IssueReport;
import com.movieplatform.entity.User;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.RoleType;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.*;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Limit;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ProfileServiceImpl implements ProfileService {

    private static final String SORT_KEY = "created_at";

    private final UserRepository userRepository;
    private final FavoriteRepository favoriteRepository;
    private final WatchlistRepository watchlistRepository;
    private final CommentRepository commentRepository;
    private final IssueReportRepository issueReportRepository;
    private final ObjectStorageClient objectStorageClient;
    private final AuditLogService auditLogService;
    private final DomainMapper domainMapper;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional
    public User resolveOrProvisionUser(Jwt jwt) {
        String sub = jwt.getSubject();
        Optional<User> existing = userRepository.findByKeycloakId(sub);
        if (existing.isPresent()) {
            return existing.get();
        }

        String email = jwt.getClaimAsString("email");
        if (email == null || email.isBlank()) {
            email = sub + "@phimbui.vn";
        }
        String givenName = jwt.getClaimAsString("given_name");
        String familyName = jwt.getClaimAsString("family_name");
        RoleType role = extractRole(jwt);

        Optional<User> byEmail = userRepository.findByEmailIgnoreCase(email);
        if (byEmail.isPresent()) {
            User u = byEmail.get();
            u.setKeycloakId(sub);
            return userRepository.save(u);
        }

        try {
            User created = User.builder()
                    .keycloakId(sub)
                    .email(email.toLowerCase(Locale.ROOT))
                    .firstName(givenName != null && !givenName.isBlank() ? givenName : "Thành")
                    .lastName(familyName != null && !familyName.isBlank() ? familyName : "Viên")
                    .role(role)
                    .accountStatus(AccountStatus.ACTIVE)
                    .isMuted(false)
                    .build();
            return userRepository.saveAndFlush(created);
        } catch (DataIntegrityViolationException raceCondition) {
            return userRepository.findByKeycloakId(sub)
                    .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        }
    }

    @Override
    @Transactional
    public AuthResponses.UserProfileResponse getOrProvisionProfile(Jwt jwt) {
        return domainMapper.toUserProfileResponse(resolveOrProvisionUser(jwt));
    }

    @Override
    @Transactional
    public AuthResponses.UserProfileResponse updateProfile(Jwt jwt, AuthRequests.UpdateProfileRequest req) {
        User user = resolveOrProvisionUser(jwt);
        user.setFirstName(stripHtml(req.getFirstName()));
        user.setLastName(stripHtml(req.getLastName()));
        if (req.getGender() != null) {
            user.setGender(stripHtml(req.getGender()));
        }
        if (req.getAvatarUrl() != null && !req.getAvatarUrl().isBlank()) {
            user.setAvatarUrl(req.getAvatarUrl().trim());
        }
        return domainMapper.toUserProfileResponse(userRepository.save(user));
    }

    @Override
    @Transactional
    public String uploadAvatar(Jwt jwt, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new AppException(ErrorCode.INVALID_KEY, "Vui lòng chọn tệp ảnh đại diện");
        }
        if (file.getSize() > 5L * 1024 * 1024) {
            throw new AppException(ErrorCode.INVALID_KEY, "Ảnh đại diện không được vượt quá 5 MB");
        }
        String ct = file.getContentType();
        if (ct == null || !ct.startsWith("image/")) {
            throw new AppException(ErrorCode.INVALID_KEY, "Chỉ hỗ trợ định dạng hình ảnh (JPG, PNG, WEBP)");
        }
        User user = resolveOrProvisionUser(jwt);
        String url = objectStorageClient.uploadFile("media/avatars", file);
        user.setAvatarUrl(url);
        userRepository.save(user);
        return url;
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<AuthResponses.UserProfileResponse> searchCustomers(
            String keyword, AccountStatus status, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, SORT_KEY);
        String cleanKeyword = keyword != null ? keyword.trim() : "";
        Limit limit = Limit.of(pageSize + 1);

        List<User> fetched;
        if (dir == CursorDirection.PREV && payload != null) {
            LocalDateTime cursorAt = cursorCodec.asDateTime(payload);
            fetched = userRepository.searchCustomersPrev(RoleType.CUSTOMER, cleanKeyword, status, cursorAt, payload.id(), limit);
        } else {
            LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
            UUID cursorId = payload != null ? payload.id() : null;
            fetched = userRepository.searchCustomersNext(RoleType.CUSTOMER, cleanKeyword, status, cursorAt, cursorId, limit);
        }

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, SORT_KEY,
                User::getCreatedAt, User::getId, domainMapper::toUserProfileResponse);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponses.CustomerDetailResponse getCustomerDetail(UUID customerId) {
        User user = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        List<EngagementResponses.CommentResponse> recentComments = commentRepository
                .findTop10ByUserIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::mapBriefComment)
                .toList();

        List<OperationsResponses.IssueReportResponse> recentIssues = issueReportRepository
                .findTop10ByReporterIdOrderByCreatedAtDesc(customerId).stream()
                .map(this::mapBriefIssue)
                .toList();

        return AuthResponses.CustomerDetailResponse.builder()
                .profile(domainMapper.toUserProfileResponse(user))
                .favoritesCount(favoriteRepository.countByUserId(customerId))
                .watchlistsCount(watchlistRepository.countByUserId(customerId))
                .commentsCount(commentRepository.countByUserId(customerId))
                .recentComments(recentComments)
                .recentIssueReports(recentIssues)
                .build();
    }

    @Override
    @Transactional
    public AuthResponses.UserProfileResponse updateCustomerByStaff(UUID customerId, AuthRequests.UpdateProfileRequest req, UUID staffId) {
        User target = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (target.getRole() == RoleType.STAFF) {
            throw new AppException(ErrorCode.CANNOT_MODIFY_STAFF);
        }
        target.setFirstName(stripHtml(req.getFirstName()));
        target.setLastName(stripHtml(req.getLastName()));
        target.setGender(req.getGender());
        if (req.getAvatarUrl() != null && !req.getAvatarUrl().isBlank()) {
            target.setAvatarUrl(req.getAvatarUrl().trim());
        }
        User saved = userRepository.save(target);
        auditLogService.record(staffId, "UPDATE_CUSTOMER_PROFILE", "USER", saved.getId(),
                "Cập nhật thông tin hồ sơ khách hàng " + saved.getEmail());
        return domainMapper.toUserProfileResponse(saved);
    }

    @SuppressWarnings("unchecked")
    private RoleType extractRole(Jwt jwt) {
        Map<String, Object> realmAccess = jwt.getClaim("realm_access");
        if (realmAccess != null && realmAccess.get("roles") instanceof List<?> roles) {
            for (Object r : roles) {
                if ("STAFF".equalsIgnoreCase(String.valueOf(r))) {
                    return RoleType.STAFF;
                }
            }
        }
        return RoleType.CUSTOMER;
    }

    private EngagementResponses.CommentResponse mapBriefComment(Comment c) {
        return EngagementResponses.CommentResponse.builder()
                .id(c.getId())
                .filmId(c.getFilm().getId())
                .filmTitle(c.getFilm().getViTitle())
                .authorId(c.getUser().getId())
                .authorName(c.getUser().getFullName())
                .content(c.getContent())
                .hasSpoiler(c.getHasSpoiler())
                .status(c.getStatus())
                .createdAt(c.getCreatedAt())
                .build();
    }

    private OperationsResponses.IssueReportResponse mapBriefIssue(IssueReport r) {
        return OperationsResponses.IssueReportResponse.builder()
                .id(r.getId())
                .filmId(r.getFilm().getId())
                .filmViTitle(r.getFilm().getViTitle())
                .filmSlug(r.getFilm().getSlug())
                .issueCategory(r.getIssueCategory())
                .note(r.getNote())
                .status(r.getStatus())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private String stripHtml(String s) {
        return s == null ? "" : s.replaceAll("<[^>]*>", "").trim();
    }
}
