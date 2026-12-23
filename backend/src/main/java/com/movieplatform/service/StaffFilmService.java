package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.FilmFormat;
import com.movieplatform.enums.Visibility;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface StaffFilmService {
    OperationsResponses.DashboardKpiResponse getOperationalKpis();
    CursorPageResponse<CatalogResponses.FilmSummaryResponse> listAllFilms(
            String keyword, FilmFormat format, Visibility visibility, String cursor, Integer size, CursorDirection direction);
    CatalogResponses.FilmDetailResponse getFilmById(UUID filmId);
    CatalogResponses.FilmDetailResponse createOrUpdateFilm(UUID filmId, DomainRequests.FilmUpsertRequest req, MultipartFile posterFile, MultipartFile backdropFile, UUID staffId);
    void publishFilm(UUID filmId, Visibility targetVisibility, UUID staffId);
    void archiveFilm(UUID filmId, UUID staffId);

    List<CatalogResponses.SeasonResponse> getSeasonsAndEpisodes(UUID filmId);
    CatalogResponses.SeasonResponse upsertSeason(UUID filmId, DomainRequests.SeasonRequest req, UUID staffId);
    void deleteSeason(UUID seasonId, UUID staffId);
    CatalogResponses.EpisodeResponse upsertEpisode(UUID seasonId, DomainRequests.EpisodeRequest req, UUID staffId);
    void deleteEpisode(UUID episodeId, UUID staffId);

    CatalogResponses.PlaybackResponse getAllMediaForStaff(UUID filmId, UUID episodeId);
    CatalogResponses.StreamingSourceResponse upsertStreamingSource(DomainRequests.StreamingSourceRequest req, UUID staffId);
    void deleteStreamingSource(UUID sourceId, UUID staffId);
    CatalogResponses.SubtitleResponse uploadSubtitle(UUID filmId, UUID episodeId, String languageLabel, Boolean isDefault, MultipartFile file, UUID staffId);
    void deleteSubtitle(UUID subtitleId, UUID staffId);
}
