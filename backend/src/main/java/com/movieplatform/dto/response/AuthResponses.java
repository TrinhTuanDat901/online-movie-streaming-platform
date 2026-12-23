package com.movieplatform.dto.response;

import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.RoleType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class AuthResponses {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UserProfileResponse {
        private UUID id;
        private String keycloakId;
        private String email;
        private String firstName;
        private String lastName;
        private String fullName;
        private String avatarUrl;
        private String gender;
        private RoleType role;
        private AccountStatus accountStatus;
        private Boolean isMuted;
        private LocalDateTime mutedUntil;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CustomerDetailResponse {
        private UserProfileResponse profile;
        private long favoritesCount;
        private long watchlistsCount;
        private long commentsCount;
        private List<EngagementResponses.CommentResponse> recentComments;
        private List<OperationsResponses.IssueReportResponse> recentIssueReports;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AuthTokenResponse {
        private String accessToken;
        private String refreshToken;
        private long expiresIn;
        private UserProfileResponse user;
    }
}
