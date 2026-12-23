package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.enums.CursorDirection;

import java.util.List;
import java.util.UUID;

public interface FilmQueryService {
    CatalogResponses.HomepageResponse getHomepage();
    CatalogResponses.TaxonomyTreeResponse getTaxonomyTree(String type);
    CursorPageResponse<CatalogResponses.FilmSummaryResponse> listFilms(
            DomainRequests.FilmFilterRequest filter, String cursor, Integer size, CursorDirection direction);
    CatalogResponses.SearchResponse searchAndFilter(
            String keyword, DomainRequests.FilmFilterRequest filter, String cursor, Integer size, CursorDirection direction);
    List<CatalogResponses.SuggestionDto> autocomplete(String keyword, int limit);
    CatalogResponses.FilmDetailResponse getFilmDetail(String slug);
    CatalogResponses.PersonFilmographyResponse getPersonFilmography(UUID personId);
    CatalogResponses.FilmSummaryResponse mapToSummary(com.movieplatform.entity.Film film);
}
