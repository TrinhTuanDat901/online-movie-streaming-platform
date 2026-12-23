package com.movieplatform.repository;

import com.movieplatform.entity.Subtitle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SubtitleRepository extends JpaRepository<Subtitle, UUID> {
    List<Subtitle> findByFilmIdOrderByIsDefaultDescLanguageLabelAsc(UUID filmId);
    List<Subtitle> findByEpisodeIdOrderByIsDefaultDescLanguageLabelAsc(UUID episodeId);
}
