package com.movieplatform.repository;

import com.movieplatform.entity.WatchlistItem;
import com.movieplatform.entity.WatchlistItemId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface WatchlistItemRepository extends JpaRepository<WatchlistItem, WatchlistItemId> {
    boolean existsByWatchlistIdAndFilmId(UUID watchlistId, UUID filmId);
    void deleteByWatchlistIdAndFilmId(UUID watchlistId, UUID filmId);
    List<WatchlistItem> findByWatchlistIdOrderByAddedAtDesc(UUID watchlistId);
}
