package com.movieplatform.service.impl;

import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.Episode;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.StreamingSource;
import com.movieplatform.entity.Subtitle;
import com.movieplatform.enums.FilmFormat;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.EpisodeRepository;
import com.movieplatform.repository.FilmRepository;
import com.movieplatform.repository.StreamingSourceRepository;
import com.movieplatform.repository.SubtitleRepository;
import com.movieplatform.service.StreamingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StreamingServiceImpl implements StreamingService {

    private final FilmRepository filmRepository;
    private final EpisodeRepository episodeRepository;
    private final StreamingSourceRepository streamingSourceRepository;
    private final SubtitleRepository subtitleRepository;
    private final DomainMapper domainMapper;

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.PlaybackResponse getActivePlaybackOptions(UUID filmId, UUID episodeId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        Episode episode = null;
        List<StreamingSource> sources;
        List<Subtitle> subtitles;

        if (episodeId != null) {
            episode = episodeRepository.findById(episodeId)
                    .orElseThrow(() -> new AppException(ErrorCode.EPISODE_NOT_FOUND));
            sources = streamingSourceRepository.findByEpisodeIdAndIsActiveTrueOrderByPriorityOrderAsc(episodeId);
            subtitles = subtitleRepository.findByEpisodeIdOrderByIsDefaultDescLanguageLabelAsc(episodeId);
        } else if (film.getFormat() == FilmFormat.MOVIE) {
            sources = streamingSourceRepository.findByFilmIdAndIsActiveTrueOrderByPriorityOrderAsc(filmId);
            subtitles = subtitleRepository.findByFilmIdOrderByIsDefaultDescLanguageLabelAsc(filmId);
        } else {
            sources = List.of();
            subtitles = List.of();
        }

        List<CatalogResponses.StreamingSourceResponse> sourceDtos = sources.stream()
                .map(domainMapper::toStreamingSourceResponse)
                .toList();

        Map<String, List<CatalogResponses.StreamingSourceResponse>> grouped = sourceDtos.stream()
                .collect(Collectors.groupingBy(
                        s -> s.getAudioVersion().name(),
                        LinkedHashMap::new,
                        Collectors.toList()));

        List<CatalogResponses.SubtitleResponse> subtitleDtos = subtitles.stream()
                .map(domainMapper::toSubtitleResponse)
                .toList();

        return CatalogResponses.PlaybackResponse.builder()
                .filmId(film.getId())
                .episodeId(episode != null ? episode.getId() : null)
                .filmTitle(film.getViTitle())
                .episodeTitle(episode != null ? ("Tập " + episode.getEpisodeNumber() + ": " + episode.getTitle()) : null)
                .playable(!sourceDtos.isEmpty())
                .trailerUrl(film.getTrailerUrl())
                .sources(sourceDtos)
                .sourcesByAudioVersion(grouped)
                .subtitles(subtitleDtos)
                .build();
    }
}
