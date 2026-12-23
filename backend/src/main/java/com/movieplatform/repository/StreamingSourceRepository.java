package com.movieplatform.repository;

import com.movieplatform.entity.StreamingSource;
import com.movieplatform.enums.AudioVersion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.UUID;

public interface StreamingSourceRepository extends JpaRepository<StreamingSource, UUID> {
    List<StreamingSource> findByFilmIdAndIsActiveTrueOrderByPriorityOrderAsc(UUID filmId);
    List<StreamingSource> findByEpisodeIdAndIsActiveTrueOrderByPriorityOrderAsc(UUID episodeId);
    List<StreamingSource> findByFilmIdOrderByPriorityOrderAsc(UUID filmId);
    List<StreamingSource> findByEpisodeIdOrderByPriorityOrderAsc(UUID episodeId);
    long countByFilmIdAndIsActiveTrue(UUID filmId);
    long countByEpisodeIdAndIsActiveTrue(UUID episodeId);

    @Query("""
            SELECT DISTINCT s.audioVersion FROM StreamingSource s
            LEFT JOIN s.film f
            LEFT JOIN s.episode e
            LEFT JOIN e.season se
            LEFT JOIN se.film ef
            WHERE s.isActive = true AND (f.id = :filmId OR ef.id = :filmId)
            """)
    List<AudioVersion> findActiveAudioVersionsByFilmId(@Param("filmId") UUID filmId);

    @Query("""
            SELECT COUNT(s) FROM StreamingSource s
            LEFT JOIN s.film f
            LEFT JOIN s.episode e
            LEFT JOIN e.season se
            LEFT JOIN se.film ef
            WHERE s.isActive = true AND (f.id = :filmId OR ef.id = :filmId)
            """)
    long countAllActiveForFilm(@Param("filmId") UUID filmId);
}
