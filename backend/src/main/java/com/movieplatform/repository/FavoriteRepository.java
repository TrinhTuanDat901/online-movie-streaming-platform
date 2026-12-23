package com.movieplatform.repository;

import com.movieplatform.entity.Favorite;
import com.movieplatform.entity.FavoriteId;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface FavoriteRepository extends JpaRepository<Favorite, FavoriteId> {
    boolean existsByUserIdAndFilmId(UUID userId, UUID filmId);
    void deleteByUserIdAndFilmId(UUID userId, UUID filmId);
    long countByUserId(UUID userId);
    long countByFilmId(UUID filmId);

    @Query("""
            SELECT f FROM Favorite f
            WHERE f.user.id = :userId
              AND (:cursorAt IS NULL OR f.createdAt < :cursorAt OR (f.createdAt = :cursorAt AND f.film.id < :cursorFilmId))
            ORDER BY f.createdAt DESC, f.film.id DESC
            """)
    List<Favorite> findKeysetNext(
            @Param("userId") UUID userId,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorFilmId") UUID cursorFilmId,
            Limit limit
    );

    @Query("""
            SELECT f FROM Favorite f
            WHERE f.user.id = :userId
              AND (f.createdAt > :cursorAt OR (f.createdAt = :cursorAt AND f.film.id > :cursorFilmId))
            ORDER BY f.createdAt ASC, f.film.id ASC
            """)
    List<Favorite> findKeysetPrev(
            @Param("userId") UUID userId,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorFilmId") UUID cursorFilmId,
            Limit limit
    );

    @Query("SELECT f.film.id, COUNT(f) FROM Favorite f WHERE f.film.visibility = 'PUBLISHED' AND f.film.isDeleted = false GROUP BY f.film.id ORDER BY COUNT(f) DESC")
    List<Object[]> findTopFavoritedFilmIds(Limit limit);
}
