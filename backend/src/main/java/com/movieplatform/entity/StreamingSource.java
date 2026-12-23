package com.movieplatform.entity;

import com.movieplatform.enums.AudioVersion;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "streaming_sources")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class StreamingSource extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "film_id")
    private Film film;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "episode_id")
    private Episode episode;

    @Enumerated(EnumType.STRING)
    @Column(name = "audio_version", nullable = false, length = 20)
    private AudioVersion audioVersion;

    @Column(name = "server_label", nullable = false, length = 100)
    private String serverLabel;

    @Column(name = "stream_url", nullable = false, length = 2048)
    private String streamUrl;

    @Column(name = "quality_tier", length = 20)
    private String qualityTier;

    @Column(name = "priority_order", nullable = false)
    @Builder.Default
    private Integer priorityOrder = 1;

    @Column(name = "is_active", nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    public void activate() {
        this.isActive = true;
    }

    public void deactivate() {
        this.isActive = false;
    }
}
