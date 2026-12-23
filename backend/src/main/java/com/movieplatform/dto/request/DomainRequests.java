package com.movieplatform.dto.request;

import com.movieplatform.enums.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public class DomainRequests {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilmFilterRequest {
        private FilmFormat format;
        private String genre;
        private String country;
        private String topic;
        private Integer year;
        private AudioVersion audioVersion;
        private String ageRating;
        private String sort; // updated, year, rating, views
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilmUpsertRequest {
        @NotBlank(message = "Tên phim tiếng Việt không được để trống")
        @Size(min = 1, max = 200)
        private String viTitle;

        @Size(max = 200)
        private String originalTitle;

        @NotBlank(message = "Slug không được để trống")
        @Size(min = 1, max = 150)
        @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug chỉ gồm chữ thường không dấu, số và dấu gạch ngang")
        private String slug;

        @NotNull(message = "Định dạng phim là bắt buộc")
        private FilmFormat format;

        private String synopsis;

        @Min(1900) @Max(2100)
        private Integer releaseYear;

        @Min(1)
        private Integer durationMinutes;

        @Size(max = 20)
        private String ageRating;

        @Size(max = 20)
        private String qualityBadge;

        private ReleaseStatus releaseStatus;

        @Min(1)
        private Integer totalPlannedEpisodes;

        private Visibility visibility;

        @Size(max = 2048)
        private String posterUrl;

        @Size(max = 2048)
        private String backdropUrl;

        @Size(max = 2048)
        private String trailerUrl;

        private List<UUID> genreIds;
        private List<UUID> countryIds;
        private List<UUID> topicIds;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SeasonRequest {
        private UUID id;
        @NotNull @Min(1)
        private Integer seasonNumber;
        @Size(max = 200)
        private String title;
        @Min(1900) @Max(2100)
        private Integer releaseYear;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class EpisodeRequest {
        private UUID id;
        @NotNull @Min(1)
        private Integer episodeNumber;
        @NotBlank @Size(min = 1, max = 200)
        private String title;
        @Min(1)
        private Integer durationMinutes;
        private LocalDate airDate;
        private EpisodeStatus status;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StreamingSourceRequest {
        private UUID id;
        private UUID filmId;
        private UUID episodeId;
        @NotNull
        private AudioVersion audioVersion;
        @NotBlank @Size(min = 1, max = 100)
        private String serverLabel;
        @NotBlank @Size(min = 10, max = 2048)
        private String streamUrl;
        @Size(max = 20)
        private String qualityTier;
        @Min(1)
        private Integer priorityOrder;
        private Boolean isActive;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TaxonomyRequest {
        @NotBlank @Size(min = 2, max = 80)
        private String name;
        @NotBlank @Size(min = 1, max = 150)
        @Pattern(regexp = "^[a-z0-9-]+$", message = "Slug không hợp lệ")
        private String slug;
        private String description;
        private Integer displayOrder;
        private Boolean isHidden;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class BannerRequest {
        @NotNull
        private UUID filmId;
        @Size(max = 255)
        private String tagline;
        @Size(max = 2048)
        private String bannerImageUrl;
        private Integer displayOrder;
        private LocalDateTime startAt;
        private LocalDateTime endAt;
        private Boolean isActive;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PersonRequest {
        @NotBlank @Size(min = 2, max = 120)
        private String fullName;
        @Size(max = 120)
        private String originalName;
        @NotNull
        private PersonRoleType roleType;
        @Size(max = 2048)
        private String portraitUrl;
        @Size(max = 80)
        private String nationality;
        private LocalDate birthDate;
        private String biography;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CreditRequest {
        @NotNull
        private UUID filmId;
        @NotNull
        private CreditRole role;
        @Size(max = 120)
        private String characterName;
        private Integer billingOrder;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class WatchlistRequest {
        @NotBlank(message = "Tên danh sách không được để trống")
        @Size(min = 1, max = 60, message = "Tên danh sách phải từ 1 đến 60 ký tự")
        private String name;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class WatchProgressRequest {
        @NotNull
        private UUID filmId;
        private UUID episodeId;
        @NotNull @Min(0)
        private Integer lastTimestampSeconds;
        @NotNull @DecimalMin("0.00") @DecimalMax("100.00")
        private BigDecimal progressPercent;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CommentRequest {
        @NotBlank(message = "Nội dung bình luận không được để trống")
        @Size(min = 1, max = 1000, message = "Bình luận tối đa 1.000 ký tự")
        private String content;
        private Boolean hasSpoiler;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class RatingRequest {
        @NotNull @Min(1) @Max(10)
        private Integer score;
        @Size(max = 1000)
        private String reviewText;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class CreateIssueReportRequest {
        @NotNull
        private UUID filmId;
        private UUID episodeId;
        private UUID streamingSourceId;
        @NotNull(message = "Vui lòng chọn loại lỗi phát phim")
        private IssueCategory issueCategory;
        @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
        private String note;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ResolveIssueRequest {
        @NotNull
        private IssueStatus status; // RESOLVED or REJECTED
        @NotBlank(message = "Vui lòng nhập ghi chú xử lý")
        @Size(min = 5, max = 1000, message = "Ghi chú xử lý phải từ 5 đến 1.000 ký tự")
        private String resolutionNote;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class ModerationActionRequest {
        @NotBlank
        private String action; // APPROVE, MARK_SPOILER, HIDE, DELETE, RESTORE
        @Size(max = 1000)
        private String reason;
        private Boolean removeLinkedRating;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class MuteCustomerRequest {
        private LocalDateTime mutedUntil;
        private Boolean unmute;
        @NotBlank(message = "Vui lòng nhập lý do kiểm duyệt")
        @Size(min = 5, max = 1000, message = "Lý do phải từ 5 đến 1.000 ký tự")
        private String reason;
    }
}
