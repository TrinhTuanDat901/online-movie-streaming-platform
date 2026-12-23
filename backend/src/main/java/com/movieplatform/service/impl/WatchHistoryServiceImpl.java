package com.movieplatform.service.impl;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.Episode;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.User;
import com.movieplatform.entity.WatchHistory;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.EpisodeRepository;
import com.movieplatform.repository.FilmRepository;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.repository.WatchHistoryRepository;
import com.movieplatform.service.WatchHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WatchHistoryServiceImpl implements WatchHistoryService {

    private static final String SORT_KEY = "last_watched_at";

    private final WatchHistoryRepository watchHistoryRepository;
    private final UserRepository userRepository;
    private final FilmRepository filmRepository;
    private final EpisodeRepository episodeRepository;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional
    public EngagementResponses.WatchHistoryResponse upsertProgress(UUID userId, DomainRequests.WatchProgressRequest req) {
        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Film film = filmRepository.findByIdAndIsDeletedFalse(req.getFilmId())
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        Episode episode = req.getEpisodeId() != null ? episodeRepository.findById(req.getEpisodeId()).orElse(null) : null;

        int safeSeconds = req.getLastTimestampSeconds() != null && req.getLastTimestampSeconds() >= 0
                ? req.getLastTimestampSeconds() : 0;

        Integer maxDurationMins = episode != null && episode.getDurationMinutes() != null
                ? episode.getDurationMinutes() : film.getDurationMinutes();
        if (maxDurationMins != null && safeSeconds > maxDurationMins * 60 + 600) {
            safeSeconds = 0;
        }

        WatchHistory history = watchHistoryRepository.findByUserIdAndFilmId(userId, film.getId())
                .orElseGet(() -> WatchHistory.builder().user(user).film(film).build());

        history.updateProgress(safeSeconds, req.getProgressPercent(), episode);
        return mapHistory(watchHistoryRepository.save(history));
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<EngagementResponses.WatchHistoryResponse> getContinueWatching(
            UUID userId, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_CATALOG_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, SORT_KEY);
        Limit limit = Limit.of(pageSize + 1);

        List<WatchHistory> fetched;
        if (dir == CursorDirection.PREV && payload != null) {
            LocalDateTime cursorAt = cursorCodec.asDateTime(payload);
            fetched = watchHistoryRepository.findKeysetPrev(userId, cursorAt, payload.id(), limit);
        } else {
            LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
            UUID cursorId = payload != null ? payload.id() : null;
            fetched = watchHistoryRepository.findKeysetNext(userId, cursorAt, cursorId, limit);
        }

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, SORT_KEY,
                WatchHistory::getLastWatchedAt, WatchHistory::getId, this::mapHistory);
    }

    @Override
    @Transactional
    public void removeEntry(UUID userId, UUID filmId) {
        watchHistoryRepository.deleteByUserIdAndFilmId(userId, filmId);
    }

    private EngagementResponses.WatchHistoryResponse mapHistory(WatchHistory h) {
        Film f = h.getFilm();
        Episode ep = h.getEpisode();
        return EngagementResponses.WatchHistoryResponse.builder()
                .id(h.getId())
                .filmId(f.getId())
                .filmSlug(f.getSlug())
                .filmViTitle(f.getViTitle())
                .filmOriginalTitle(f.getOriginalTitle())
                .posterUrl(f.getPosterUrl())
                .backdropUrl(f.getBackdropUrl())
                .episodeId(ep != null ? ep.getId() : null)
                .episodeNumber(ep != null ? ep.getEpisodeNumber() : null)
                .episodeTitle(ep != null ? ep.getTitle() : null)
                .lastTimestampSeconds(h.getLastTimestampSeconds())
                .durationMinutes(ep != null && ep.getDurationMinutes() != null ? ep.getDurationMinutes() : f.getDurationMinutes())
                .progressPercent(h.getProgressPercent())
                .lastWatchedAt(h.getLastWatchedAt())
                .build();
    }
}
