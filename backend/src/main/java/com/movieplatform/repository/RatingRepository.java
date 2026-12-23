package com.movieplatform.repository;

import com.movieplatform.entity.Rating;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface RatingRepository extends JpaRepository<Rating, UUID> {
    Optional<Rating> findByUserIdAndFilmId(UUID userId, UUID filmId);
    void deleteByUserIdAndFilmId(UUID userId, UUID filmId);
    List<Rating> findByFilmIdOrderByUpdatedAtDesc(UUID filmId);
    long countByFilmId(UUID filmId);

    @Query("SELECT AVG(r.score) FROM Rating r WHERE r.film.id = :filmId")
    Double calculateAverageScoreByFilmId(@Param("filmId") UUID filmId);
}
