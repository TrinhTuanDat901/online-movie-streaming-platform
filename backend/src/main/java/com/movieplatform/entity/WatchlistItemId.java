package com.movieplatform.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import lombok.*;

import java.io.Serializable;
import java.util.UUID;

@Embeddable
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode
public class WatchlistItemId implements Serializable {
    @Column(name = "watchlist_id")
    private UUID watchlistId;

    @Column(name = "film_id")
    private UUID filmId;
}
