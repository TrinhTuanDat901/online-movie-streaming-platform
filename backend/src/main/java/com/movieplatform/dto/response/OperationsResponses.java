package com.movieplatform.dto.response;

import com.movieplatform.enums.CommentStatus;
import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class OperationsResponses {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class IssueReportResponse {
        private UUID id;
        private UUID reporterUserId;
        private String reporterEmail;
        private String reporterName;
        private UUID filmId;
        private String filmSlug;
        private String filmViTitle;
        private UUID episodeId;
        private Integer episodeNumber;
        private String episodeTitle;
        private UUID streamingSourceId;
        private String serverLabel;
        private String audioVersion;
        private String streamUrl;
        private IssueCategory issueCategory;
        private String note;
        private IssueStatus status;
        private String resolutionNote;
        private UUID resolvedByStaffId;
        private String resolvedByStaffName;
        private LocalDateTime createdAt;
        private LocalDateTime resolvedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CommentModerationResponse {
        private UUID id;
        private UUID filmId;
        private String filmTitle;
        private String filmSlug;
        private UUID authorId;
        private String authorName;
        private String authorEmail;
        private Boolean authorIsMuted;
        private LocalDateTime authorMutedUntil;
        private String content;
        private Boolean hasSpoiler;
        private CommentStatus status;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class AuditLogResponse {
        private UUID id;
        private UUID staffUserId;
        private String staffName;
        private String staffEmail;
        private String actionType;
        private String targetEntity;
        private UUID targetEntityId;
        private String reason;
        private LocalDateTime createdAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class DashboardKpiResponse {
        private long totalPublishedFilms;
        private long totalDraftFilms;
        private long totalPublishedEpisodes;
        private long totalRegisteredCustomers;
        private long openIssueReports;
        private long flaggedComments;
        private long totalViews;
        private List<IssueReportResponse> recentOpenIssues;
        private List<CatalogResponses.FilmSummaryResponse> recentFilms;
        private List<AuthResponses.UserProfileResponse> recentCustomers;
        private List<AuditLogResponse> recentAuditLogs;
    }
}
