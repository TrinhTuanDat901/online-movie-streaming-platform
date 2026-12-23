package com.movieplatform.repository;

import com.movieplatform.entity.Season;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SeasonRepository extends JpaRepository<Season, UUID> {
    List<Season> findByFilmIdOrderBySeasonNumberAsc(UUID filmId);
    boolean existsByFilmIdAndSeasonNumber(UUID filmId, Integer seasonNumber);
    boolean existsByFilmIdAndSeasonNumberAndIdNot(UUID filmId, Integer seasonNumber, UUID id);
}
