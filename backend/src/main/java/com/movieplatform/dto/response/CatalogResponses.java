package com.movieplatform.dto.response;

import com.movieplatform.enums.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class CatalogResponses {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TaxonomyResponse {
        private UUID id;
        private String name;
        private String slug;
        private String description;
        private Integer displayOrder;
        private Boolean isHidden;
        private Long filmCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class TaxonomyTreeResponse {
        private List<TaxonomyResponse> genres;
        private List<TaxonomyResponse> countries;
        private List<TaxonomyResponse> topics;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilmSummaryResponse {
        private UUID id;
        private String viTitle;
        private String originalTitle;
        private String slug;
        private FilmFormat format;
        private Integer releaseYear;
        private Integer durationMinutes;
        private String ageRating;
        private String qualityBadge;
        private ReleaseStatus releaseStatus;
        private Integer totalPlannedEpisodes;
        private Long publishedEpisodeCount;
        private String episodeProgressBadge;
        private Visibility visibility;
        private String posterUrl;
        private String backdropUrl;
        private BigDecimal averageRating;
        private Long viewCount;
        private List<String> audioVersions;
        private List<TaxonomyResponse> genres;
        private List<TaxonomyResponse> countries;
        private List<TaxonomyResponse> topics;
        private LocalDateTime updatedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class EpisodeResponse {
        private UUID id;
        private UUID seasonId;
        private Integer episodeNumber;
        private String title;
        private Integer durationMinutes;
        private LocalDate airDate;
        private EpisodeStatus status;
        private Long activeServerCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SeasonResponse {
        private UUID id;
        private UUID filmId;
        private Integer seasonNumber;
        private String title;
        private Integer releaseYear;
        private List<EpisodeResponse> episodes;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilmCreditResponse {
        private UUID personId;
        private String fullName;
        private String originalName;
        private String portraitUrl;
        private CreditRole role;
        private String characterName;
        private Integer billingOrder;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class FilmDetailResponse {
        private UUID id;
        private String viTitle;
        private String originalTitle;
        private String slug;
        private FilmFormat format;
        private String synopsis;
        private Integer releaseYear;
        private Integer durationMinutes;
        private String ageRating;
        private String qualityBadge;
        private ReleaseStatus releaseStatus;
        private Integer totalPlannedEpisodes;
        private Long publishedEpisodeCount;
        private String episodeProgressBadge;
        private Visibility visibility;
        private String posterUrl;
        private String backdropUrl;
        private String trailerUrl;
        private BigDecimal averageRating;
        private Long ratingCount;
        private Long viewCount;
        private Boolean hasActiveStream;
        private List<String> audioVersions;
        private List<TaxonomyResponse> genres;
        private List<TaxonomyResponse> countries;
        private List<TaxonomyResponse> topics;
        private List<FilmCreditResponse> credits;
        private List<SeasonResponse> seasons;
        private List<FilmSummaryResponse> recommendedFilms;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class StreamingSourceResponse {
        private UUID id;
        private UUID filmId;
        private UUID episodeId;
        private AudioVersion audioVersion;
        private String serverLabel;
        private String streamUrl;
        private String qualityTier;
        private Integer priorityOrder;
        private Boolean isActive;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SubtitleResponse {
        private UUID id;
        private UUID filmId;
        private UUID episodeId;
        private String languageLabel;
        private String fileUrl;
        private String format;
        private Boolean isDefault;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PlaybackResponse {
        private UUID filmId;
        private UUID episodeId;
        private String filmTitle;
        private String episodeTitle;
        private Boolean playable;
        private String trailerUrl;
        private List<StreamingSourceResponse> sources;
        private Map<String, List<StreamingSourceResponse>> sourcesByAudioVersion;
        private List<SubtitleResponse> subtitles;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class BannerResponse {
        private UUID id;
        private UUID filmId;
        private String filmSlug;
        private String filmViTitle;
        private String filmOriginalTitle;
        private String filmSynopsis;
        private String qualityBadge;
        private String ageRating;
        private Integer releaseYear;
        private FilmFormat format;
        private BigDecimal averageRating;
        private List<String> audioVersions;
        private List<String> genreNames;
        private String tagline;
        private String bannerImageUrl;
        private Integer displayOrder;
        private LocalDateTime startAt;
        private LocalDateTime endAt;
        private Boolean isActive;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class HomepageSection {
        private String key;
        private String title;
        private String linkUrl;
        private List<FilmSummaryResponse> films;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RankingItem {
        private int rank;
        private UUID id;
        private String slug;
        private String title;
        private String subtitle;
        private String posterUrl;
        private Long metricValue;
        private String metricLabel;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class HomepageResponse {
        private List<BannerResponse> heroBanners;
        private List<TaxonomyResponse> featuredTopics;
        private List<HomepageSection> carousels;
        private List<RankingItem> topTrending;
        private List<RankingItem> topCommented;
        private List<RankingItem> topFavorited;
        private List<TaxonomyResponse> hotGenres;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SuggestionDto {
        private UUID id;
        private String type; // FILM or PERSON
        private String title;
        private String subtitle;
        private String slug;
        private String imageUrl;
        private Integer releaseYear;
        private String qualityBadge;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PersonResponse {
        private UUID id;
        private String fullName;
        private String originalName;
        private PersonRoleType roleType;
        private String portraitUrl;
        private String nationality;
        private LocalDate birthDate;
        private String biography;
        private Long filmCount;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PersonFilmographyItem {
        private FilmSummaryResponse film;
        private CreditRole role;
        private String characterName;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class PersonFilmographyResponse {
        private PersonResponse person;
        private List<PersonFilmographyItem> credits;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class SearchResponse {
        private String keyword;
        private com.movieplatform.dto.common.CursorPageResponse<FilmSummaryResponse> films;
        private List<PersonResponse> people;
    }
}
