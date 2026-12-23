package com.movieplatform.repository;

import com.movieplatform.entity.WatchHistory;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface WatchHistoryRepository extends JpaRepository<WatchHistory, UUID> {
    Optional<WatchHistory> findByUserIdAndFilmId(UUID userId, UUID filmId);
    void deleteByUserIdAndFilmId(UUID userId, UUID filmId);

    @Query("""
            SELECT w FROM WatchHistory w
            WHERE w.user.id = :userId
              AND (:cursorAt IS NULL OR w.lastWatchedAt < :cursorAt OR (w.lastWatchedAt = :cursorAt AND w.id < :cursorId))
            ORDER BY w.lastWatchedAt DESC, w.id DESC
            """)
    List<WatchHistory> findKeysetNext(
            @Param("userId") UUID userId,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT w FROM WatchHistory w
            WHERE w.user.id = :userId
              AND (w.lastWatchedAt > :cursorAt OR (w.lastWatchedAt = :cursorAt AND w.id > :cursorId))
            ORDER BY w.lastWatchedAt ASC, w.id ASC
            """)
    List<WatchHistory> findKeysetPrev(
            @Param("userId") UUID userId,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );
}
