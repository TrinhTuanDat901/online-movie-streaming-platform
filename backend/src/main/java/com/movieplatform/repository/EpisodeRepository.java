package com.movieplatform.repository;

import com.movieplatform.entity.Episode;
import com.movieplatform.enums.EpisodeStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface EpisodeRepository extends JpaRepository<Episode, UUID> {
    List<Episode> findBySeasonIdOrderByEpisodeNumberAsc(UUID seasonId);
    List<Episode> findBySeasonIdAndStatusOrderByEpisodeNumberAsc(UUID seasonId, EpisodeStatus status);
    boolean existsBySeasonIdAndEpisodeNumber(UUID seasonId, Integer episodeNumber);
    boolean existsBySeasonIdAndEpisodeNumberAndIdNot(UUID seasonId, Integer episodeNumber, UUID id);
    long countByStatus(EpisodeStatus status);

    @Query("SELECT COUNT(e) FROM Episode e WHERE e.season.film.id = :filmId AND e.status = :status")
    long countByFilmIdAndStatus(@Param("filmId") UUID filmId, @Param("status") EpisodeStatus status);
}
