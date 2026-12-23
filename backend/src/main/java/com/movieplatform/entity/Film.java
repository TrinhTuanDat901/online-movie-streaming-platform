package com.movieplatform.entity;

import com.movieplatform.enums.FilmFormat;
import com.movieplatform.enums.ReleaseStatus;
import com.movieplatform.enums.Visibility;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.Set;

@Entity
@Table(name = "films")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Film extends BaseEntity {

    @Column(name = "vi_title", nullable = false, length = 200)
    private String viTitle;

    @Column(name = "original_title", length = 200)
    private String originalTitle;

    @Column(name = "slug", nullable = false, unique = true, length = 150)
    private String slug;

    @Enumerated(EnumType.STRING)
    @Column(name = "format", nullable = false, length = 20)
    private FilmFormat format;

    @Column(name = "synopsis", columnDefinition = "TEXT")
    private String synopsis;

    @Column(name = "release_year")
    private Integer releaseYear;

    @Column(name = "duration_minutes")
    private Integer durationMinutes;

    @Column(name = "age_rating", length = 20)
    private String ageRating;

    @Column(name = "quality_badge", length = 20)
    private String qualityBadge;

    @Enumerated(EnumType.STRING)
    @Column(name = "release_status", nullable = false, length = 20)
    @Builder.Default
    private ReleaseStatus releaseStatus = ReleaseStatus.UPCOMING;

    @Column(name = "total_planned_episodes")
    private Integer totalPlannedEpisodes;

    @Enumerated(EnumType.STRING)
    @Column(name = "visibility", nullable = false, length = 20)
    @Builder.Default
    private Visibility visibility = Visibility.DRAFT;

    @Column(name = "poster_url", length = 2048)
    private String posterUrl;

    @Column(name = "backdrop_url", length = 2048)
    private String backdropUrl;

    @Column(name = "trailer_url", length = 2048)
    private String trailerUrl;

    @Column(name = "average_rating", nullable = false, precision = 3, scale = 1)
    @Builder.Default
    private BigDecimal averageRating = BigDecimal.ZERO.setScale(1);

    @Column(name = "view_count", nullable = false)
    @Builder.Default
    private Long viewCount = 0L;

    @Column(name = "is_deleted", nullable = false)
    @Builder.Default
    private Boolean isDeleted = false;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "film_genres",
            joinColumns = @JoinColumn(name = "film_id"),
            inverseJoinColumns = @JoinColumn(name = "genre_id")
    )
    @Builder.Default
    private Set<Genre> genres = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "film_countries",
            joinColumns = @JoinColumn(name = "film_id"),
            inverseJoinColumns = @JoinColumn(name = "country_id")
    )
    @Builder.Default
    private Set<Country> countries = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "film_topics",
            joinColumns = @JoinColumn(name = "film_id"),
            inverseJoinColumns = @JoinColumn(name = "topic_id")
    )
    @Builder.Default
    private Set<Topic> topics = new HashSet<>();

    public void publish() {
        this.visibility = Visibility.PUBLISHED;
    }

    public void hide() {
        this.visibility = Visibility.HIDDEN;
    }

    public void softDelete() {
        this.isDeleted = true;
        this.visibility = Visibility.HIDDEN;
    }
}
