package com.movieplatform.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "watch_history", uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "film_id"}))
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WatchHistory extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "film_id", nullable = false)
    private Film film;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    @Column(name = "last_timestamp_seconds", nullable = false)
    @Builder.Default
    private Integer lastTimestampSeconds = 0;

    @Column(name = "progress_percent", nullable = false, precision = 5, scale = 2)
    @Builder.Default
    private BigDecimal progressPercent = BigDecimal.ZERO.setScale(2);

    @Column(name = "last_watched_at", nullable = false)
    @Builder.Default
    private LocalDateTime lastWatchedAt = LocalDateTime.now();

    public void updateProgress(int timestampSeconds, BigDecimal percent, Episode ep) {
        this.lastTimestampSeconds = Math.max(0, timestampSeconds);
        BigDecimal clamped = percent == null ? BigDecimal.ZERO : percent.max(BigDecimal.ZERO).min(BigDecimal.valueOf(100));
        this.progressPercent = clamped;
        this.episode = ep;
        this.lastWatchedAt = LocalDateTime.now();
    }
}
