package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.enums.AudioVersion;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.FilmFormat;
import com.movieplatform.service.FilmQueryService;
import com.movieplatform.service.StreamingService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class PublicCatalogController {

    private final FilmQueryService filmQueryService;
    private final StreamingService streamingService;

    @GetMapping("/public/homepage")
    public ApiResponse<CatalogResponses.HomepageResponse> getHomepage() {
        return ApiResponse.ok(filmQueryService.getHomepage());
    }

    @GetMapping("/taxonomies")
    public ApiResponse<CatalogResponses.TaxonomyTreeResponse> getTaxonomies(
            @RequestParam(required = false) String type) {
        return ApiResponse.ok(filmQueryService.getTaxonomyTree(type));
    }

    @GetMapping("/films")
    public ApiResponse<CursorPageResponse<CatalogResponses.FilmSummaryResponse>> listFilms(
            @RequestParam(required = false) FilmFormat format,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) AudioVersion audioVersion,
            @RequestParam(required = false) String ageRating,
            @RequestParam(required = false, defaultValue = "updated") String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        DomainRequests.FilmFilterRequest filter = DomainRequests.FilmFilterRequest.builder()
                .format(format).genre(genre).country(country).topic(topic)
                .year(year).audioVersion(audioVersion).ageRating(ageRating).sort(sort)
                .build();
        return ApiResponse.ok(filmQueryService.listFilms(filter, cursor, size, direction));
    }

    @GetMapping("/films/search")
    public ApiResponse<CatalogResponses.SearchResponse> searchFilms(
            @RequestParam(defaultValue = "") String keyword,
            @RequestParam(required = false) FilmFormat format,
            @RequestParam(required = false) String genre,
            @RequestParam(required = false) String country,
            @RequestParam(required = false) String topic,
            @RequestParam(required = false) Integer year,
            @RequestParam(required = false) AudioVersion audioVersion,
            @RequestParam(required = false) String ageRating,
            @RequestParam(required = false, defaultValue = "updated") String sort,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        DomainRequests.FilmFilterRequest filter = DomainRequests.FilmFilterRequest.builder()
                .format(format).genre(genre).country(country).topic(topic)
                .year(year).audioVersion(audioVersion).ageRating(ageRating).sort(sort)
                .build();
        return ApiResponse.ok(filmQueryService.searchAndFilter(keyword, filter, cursor, size, direction));
    }

    @GetMapping("/films/autocomplete")
    public ApiResponse<List<CatalogResponses.SuggestionDto>> autocomplete(
            @RequestParam String keyword,
            @RequestParam(defaultValue = "8") int limit) {
        return ApiResponse.ok(filmQueryService.autocomplete(keyword, limit));
    }

    @GetMapping("/films/{slug}")
    public ApiResponse<CatalogResponses.FilmDetailResponse> getFilmDetail(@PathVariable String slug) {
        return ApiResponse.ok(filmQueryService.getFilmDetail(slug));
    }

    @GetMapping("/films/{filmId}/streams")
    public ApiResponse<CatalogResponses.PlaybackResponse> getStreamingSources(
            @PathVariable UUID filmId,
            @RequestParam(required = false) UUID episodeId) {
        return ApiResponse.ok(streamingService.getActivePlaybackOptions(filmId, episodeId));
    }

    @GetMapping("/people/{id}")
    public ApiResponse<CatalogResponses.PersonFilmographyResponse> getPerson(@PathVariable UUID id) {
        return ApiResponse.ok(filmQueryService.getPersonFilmography(id));
    }
}
