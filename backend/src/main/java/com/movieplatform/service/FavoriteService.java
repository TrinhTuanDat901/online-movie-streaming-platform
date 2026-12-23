package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.enums.CursorDirection;

import java.util.UUID;

public interface FavoriteService {
    void addFavorite(UUID userId, UUID filmId);
    void removeFavorite(UUID userId, UUID filmId);
    boolean isFavorited(UUID userId, UUID filmId);
    CursorPageResponse<CatalogResponses.FilmSummaryResponse> getMyFavorites(
            UUID userId, String cursor, Integer size, CursorDirection direction);
}
