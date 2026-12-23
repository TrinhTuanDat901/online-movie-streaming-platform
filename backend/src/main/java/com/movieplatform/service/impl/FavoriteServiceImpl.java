package com.movieplatform.service.impl;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.Favorite;
import com.movieplatform.entity.FavoriteId;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.FavoriteRepository;
import com.movieplatform.repository.FilmRepository;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.service.FavoriteService;
import com.movieplatform.service.FilmQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FavoriteServiceImpl implements FavoriteService {

    private static final String SORT_KEY = "created_at";

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final FilmRepository filmRepository;
    private final FilmQueryService filmQueryService;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional
    public void addFavorite(UUID userId, UUID filmId) {
        if (favoriteRepository.existsByUserIdAndFilmId(userId, filmId)) {
            return;
        }
        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId).orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        Favorite fav = Favorite.builder()
                .id(new FavoriteId(userId, filmId))
                .user(user)
                .film(film)
                .build();
        favoriteRepository.save(fav);
    }

    @Override
    @Transactional
    public void removeFavorite(UUID userId, UUID filmId) {
        favoriteRepository.deleteByUserIdAndFilmId(userId, filmId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isFavorited(UUID userId, UUID filmId) {
        return favoriteRepository.existsByUserIdAndFilmId(userId, filmId);
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<CatalogResponses.FilmSummaryResponse> getMyFavorites(
            UUID userId, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_CATALOG_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, SORT_KEY);
        Limit limit = Limit.of(pageSize + 1);

        List<Favorite> fetched;
        if (dir == CursorDirection.PREV && payload != null) {
            LocalDateTime cursorAt = cursorCodec.asDateTime(payload);
            fetched = favoriteRepository.findKeysetPrev(userId, cursorAt, payload.id(), limit);
        } else {
            LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
            UUID cursorFilmId = payload != null ? payload.id() : null;
            fetched = favoriteRepository.findKeysetNext(userId, cursorAt, cursorFilmId, limit);
        }

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, SORT_KEY,
                Favorite::getCreatedAt, f -> f.getFilm().getId(),
                f -> filmQueryService.mapToSummary(f.getFilm()));
    }
}
