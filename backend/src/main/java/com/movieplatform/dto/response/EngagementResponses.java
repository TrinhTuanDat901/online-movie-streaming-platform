package com.movieplatform.dto.response;

import com.movieplatform.enums.CommentStatus;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class EngagementResponses {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class WatchlistResponse {
        private UUID id;
        private String name;
        private int filmCount;
        private List<CatalogResponses.FilmSummaryResponse> films;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class WatchHistoryResponse {
        private UUID id;
        private UUID filmId;
        private String filmSlug;
        private String filmViTitle;
        private String filmOriginalTitle;
        private String posterUrl;
        private String backdropUrl;
        private UUID episodeId;
        private Integer episodeNumber;
        private String episodeTitle;
        private Integer lastTimestampSeconds;
        private Integer durationMinutes;
        private BigDecimal progressPercent;
        private LocalDateTime lastWatchedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CommentResponse {
        private UUID id;
        private UUID filmId;
        private String filmTitle;
        private UUID parentCommentId;
        private UUID authorId;
        private String authorName;
        private String authorAvatarUrl;
        private String authorRole;
        private String content;
        private Boolean hasSpoiler;
        private CommentStatus status;
        private LocalDateTime createdAt;
        private List<CommentResponse> replies;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RatingResponse {
        private UUID id;
        private UUID filmId;
        private UUID userId;
        private String authorName;
        private Integer score;
        private String reviewText;
        private BigDecimal updatedFilmAverageRating;
        private LocalDateTime updatedAt;
    }
}
