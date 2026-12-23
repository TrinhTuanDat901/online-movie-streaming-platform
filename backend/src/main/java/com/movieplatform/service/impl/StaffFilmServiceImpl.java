package com.movieplatform.service.impl;

import com.movieplatform.client.ObjectStorageClient;
import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.*;
import com.movieplatform.enums.*;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.*;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.SearchSyncService;
import com.movieplatform.service.StaffFilmService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StaffFilmServiceImpl implements StaffFilmService {

    private final FilmRepository filmRepository;
    private final FilmKeysetRepository filmKeysetRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final StreamingSourceRepository streamingSourceRepository;
    private final SubtitleRepository subtitleRepository;
    private final GenreRepository genreRepository;
    private final CountryRepository countryRepository;
    private final TopicRepository topicRepository;
    private final UserRepository userRepository;
    private final IssueReportRepository issueReportRepository;
    private final CommentRepository commentRepository;
    private final ObjectStorageClient objectStorageClient;
    private final RedisCacheClient redisCacheClient;
    private final SearchSyncService searchSyncService;
    private final AuditLogService auditLogService;
    private final FilmQueryServiceImpl filmQueryService;
    private final DomainMapper domainMapper;
    private final CursorCodec cursorCodec;

    private static final String STAFF_FILM_SORT_KEY = "updated";

    @Override
    @Transactional(readOnly = true)
    public OperationsResponses.DashboardKpiResponse getOperationalKpis() {
        List<OperationsResponses.IssueReportResponse> recentIssues = issueReportRepository
                .findTop5ByStatusOrderByCreatedAtDesc(IssueStatus.OPEN).stream()
                .map(r -> OperationsResponses.IssueReportResponse.builder()
                        .id(r.getId())
                        .filmId(r.getFilm().getId())
                        .filmSlug(r.getFilm().getSlug())
                        .filmViTitle(r.getFilm().getViTitle())
                        .episodeId(r.getEpisode() != null ? r.getEpisode().getId() : null)
                        .episodeNumber(r.getEpisode() != null ? r.getEpisode().getEpisodeNumber() : null)
                        .serverLabel(r.getStreamingSource() != null ? r.getStreamingSource().getServerLabel() : null)
                        .issueCategory(r.getIssueCategory())
                        .note(r.getNote())
                        .status(r.getStatus())
                        .reporterEmail(r.getReporter() != null ? r.getReporter().getEmail() : "Khách vãng lai")
                        .createdAt(r.getCreatedAt())
                        .build())
                .toList();

        List<CatalogResponses.FilmSummaryResponse> recentFilms = filmRepository
                .findByVisibilityAndIsDeletedFalseOrderByUpdatedAtDesc(Visibility.PUBLISHED, Limit.of(5))
                .stream().map(filmQueryService::mapToSummary).toList();

        List<AuthResponses.UserProfileResponse> recentCustomers = userRepository
                .findTop5ByRoleOrderByCreatedAtDesc(RoleType.CUSTOMER).stream()
                .map(domainMapper::toUserProfileResponse).toList();

        return OperationsResponses.DashboardKpiResponse.builder()
                .totalPublishedFilms(filmRepository.countByVisibilityAndIsDeletedFalse(Visibility.PUBLISHED))
                .totalDraftFilms(filmRepository.countByVisibilityAndIsDeletedFalse(Visibility.DRAFT))
                .totalPublishedEpisodes(episodeRepository.countByStatus(EpisodeStatus.PUBLISHED))
                .totalRegisteredCustomers(userRepository.countByRole(RoleType.CUSTOMER))
                .openIssueReports(issueReportRepository.countByStatus(IssueStatus.OPEN))
                .flaggedComments(commentRepository.countByStatus(CommentStatus.FLAGGED))
                .totalViews(filmRepository.sumTotalViews())
                .recentOpenIssues(recentIssues)
                .recentFilms(recentFilms)
                .recentCustomers(recentCustomers)
                .recentAuditLogs(auditLogService.getRecentLogs())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<CatalogResponses.FilmSummaryResponse> listAllFilms(
            String keyword, FilmFormat format, Visibility visibility,
            String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, STAFF_FILM_SORT_KEY);

        List<Film> fetched = filmKeysetRepository.fetchStaffCatalogKeyset(
                keyword, format, visibility, payload, dir, pageSize + 1
        );

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, STAFF_FILM_SORT_KEY,
                Film::getUpdatedAt, Film::getId, filmQueryService::mapToSummary
        );
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.FilmDetailResponse getFilmById(UUID filmId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        return filmQueryService.buildFilmDetail(film, false);
    }

    @Override
    @Transactional
    public CatalogResponses.FilmDetailResponse createOrUpdateFilm(
            UUID filmId, DomainRequests.FilmUpsertRequest req,
            MultipartFile posterFile, MultipartFile backdropFile, UUID staffId) {

        String cleanSlug = req.getSlug().trim().toLowerCase(Locale.ROOT);
        boolean isCreate = (filmId == null);

        if (isCreate && filmRepository.existsBySlug(cleanSlug)) {
            throw new AppException(ErrorCode.SLUG_CONFLICT);
        }
        if (!isCreate && filmRepository.existsBySlugAndIdNot(cleanSlug, filmId)) {
            throw new AppException(ErrorCode.SLUG_CONFLICT);
        }

        Film film = isCreate
                ? new Film()
                : filmRepository.findByIdAndIsDeletedFalse(filmId)
                        .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        film.setViTitle(req.getViTitle().trim());
        film.setOriginalTitle(req.getOriginalTitle() != null ? req.getOriginalTitle().trim() : null);
        film.setSlug(cleanSlug);
        film.setFormat(req.getFormat());
        film.setSynopsis(req.getSynopsis());
        film.setReleaseYear(req.getReleaseYear());
        film.setDurationMinutes(req.getDurationMinutes());
        film.setAgeRating(FilmQueryServiceImpl.normalizeAgeRatingDisplay(req.getAgeRating()));
        film.setQualityBadge(req.getQualityBadge());
        film.setReleaseStatus(req.getReleaseStatus() != null ? req.getReleaseStatus() : ReleaseStatus.UPCOMING);
        film.setTotalPlannedEpisodes(req.getTotalPlannedEpisodes());
        film.setVisibility(req.getVisibility() != null ? req.getVisibility() : Visibility.DRAFT);
        film.setTrailerUrl(req.getTrailerUrl());

        if (posterFile != null && !posterFile.isEmpty()) {
            film.setPosterUrl(objectStorageClient.uploadFile("media/posters", posterFile));
        } else if (req.getPosterUrl() != null) {
            film.setPosterUrl(req.getPosterUrl());
        }

        if (backdropFile != null && !backdropFile.isEmpty()) {
            film.setBackdropUrl(objectStorageClient.uploadFile("media/backdrops", backdropFile));
        } else if (req.getBackdropUrl() != null) {
            film.setBackdropUrl(req.getBackdropUrl());
        }

        if (req.getGenreIds() != null) {
            film.setGenres(new HashSet<>(genreRepository.findAllById(req.getGenreIds())));
        }
        if (req.getCountryIds() != null) {
            film.setCountries(new HashSet<>(countryRepository.findAllById(req.getCountryIds())));
        }
        if (req.getTopicIds() != null) {
            film.setTopics(new HashSet<>(topicRepository.findAllById(req.getTopicIds())));
        }

        Film saved = filmRepository.save(film);
        syncAndEvict(saved);
        auditLogService.record(staffId, isCreate ? "CREATE_FILM" : "UPDATE_FILM", "FILM", saved.getId(),
                (isCreate ? "Tạo mới phim: " : "Cập nhật phim: ") + saved.getViTitle());
        return filmQueryService.buildFilmDetail(saved, false);
    }

    @Override
    @Transactional
    public void publishFilm(UUID filmId, Visibility targetVisibility, UUID staffId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        Visibility next = targetVisibility != null ? targetVisibility
                : (film.getVisibility() == Visibility.PUBLISHED ? Visibility.HIDDEN : Visibility.PUBLISHED);
        film.setVisibility(next);
        Film saved = filmRepository.save(film);
        syncAndEvict(saved);
        auditLogService.record(staffId, next == Visibility.PUBLISHED ? "PUBLISH_FILM" : "UNPUBLISH_FILM",
                "FILM", saved.getId(), "Chuyển trạng thái hiển thị sang " + next + " cho " + saved.getViTitle());
    }

    @Override
    @Transactional
    public void archiveFilm(UUID filmId, UUID staffId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        film.softDelete();
        filmRepository.save(film);
        searchSyncService.removeFilmDocument(filmId);
        redisCacheClient.evictByPrefix("cache:homepage:");
        auditLogService.record(staffId, "ARCHIVE_FILM", "FILM", filmId, "Lưu trữ / xóa mềm phim: " + film.getViTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogResponses.SeasonResponse> getSeasonsAndEpisodes(UUID filmId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        return filmQueryService.buildFilmDetail(film, false).getSeasons();
    }

    @Override
    @Transactional
    public CatalogResponses.SeasonResponse upsertSeason(UUID filmId, DomainRequests.SeasonRequest req, UUID staffId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        boolean isCreate = req.getId() == null;
        if (isCreate && seasonRepository.existsByFilmIdAndSeasonNumber(filmId, req.getSeasonNumber())) {
            throw new AppException(ErrorCode.DUPLICATE_SEASON_NUMBER);
        }
        if (!isCreate && seasonRepository.existsByFilmIdAndSeasonNumberAndIdNot(filmId, req.getSeasonNumber(), req.getId())) {
            throw new AppException(ErrorCode.DUPLICATE_SEASON_NUMBER);
        }

        Season season = isCreate
                ? Season.builder().film(film).build()
                : seasonRepository.findById(req.getId()).orElseThrow(() -> new AppException(ErrorCode.SEASON_NOT_FOUND));

        season.setSeasonNumber(req.getSeasonNumber());
        season.setTitle(req.getTitle());
        season.setReleaseYear(req.getReleaseYear());
        Season saved = seasonRepository.save(season);

        auditLogService.record(staffId, isCreate ? "CREATE_SEASON" : "UPDATE_SEASON", "SEASON", saved.getId(),
                "Mùa " + saved.getSeasonNumber() + " - " + film.getViTitle());
        return CatalogResponses.SeasonResponse.builder()
                .id(saved.getId())
                .filmId(filmId)
                .seasonNumber(saved.getSeasonNumber())
                .title(saved.getTitle())
                .releaseYear(saved.getReleaseYear())
                .episodes(List.of())
                .build();
    }

    @Override
    @Transactional
    public void deleteSeason(UUID seasonId, UUID staffId) {
        Season season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new AppException(ErrorCode.SEASON_NOT_FOUND));
        Film film = season.getFilm();
        seasonRepository.delete(season);
        redisCacheClient.evictByPrefix("cache:homepage:");
        auditLogService.record(staffId, "DELETE_SEASON", "SEASON", seasonId,
                "Xóa Mùa " + season.getSeasonNumber() + " của " + film.getViTitle());
    }

    @Override
    @Transactional
    public CatalogResponses.EpisodeResponse upsertEpisode(UUID seasonId, DomainRequests.EpisodeRequest req, UUID staffId) {
        Season season = seasonRepository.findById(seasonId)
                .orElseThrow(() -> new AppException(ErrorCode.SEASON_NOT_FOUND));
        boolean isCreate = req.getId() == null;
        if (isCreate && episodeRepository.existsBySeasonIdAndEpisodeNumber(seasonId, req.getEpisodeNumber())) {
            throw new AppException(ErrorCode.DUPLICATE_EPISODE_NUMBER);
        }
        if (!isCreate && episodeRepository.existsBySeasonIdAndEpisodeNumberAndIdNot(seasonId, req.getEpisodeNumber(), req.getId())) {
            throw new AppException(ErrorCode.DUPLICATE_EPISODE_NUMBER);
        }

        Episode ep = isCreate
                ? Episode.builder().season(season).build()
                : episodeRepository.findById(req.getId()).orElseThrow(() -> new AppException(ErrorCode.EPISODE_NOT_FOUND));

        ep.setEpisodeNumber(req.getEpisodeNumber());
        ep.setTitle(req.getTitle().trim());
        ep.setDurationMinutes(req.getDurationMinutes());
        ep.setAirDate(req.getAirDate());
        ep.setStatus(req.getStatus() != null ? req.getStatus() : EpisodeStatus.PUBLISHED);
        Episode saved = episodeRepository.save(ep);

        // Sync series progress & update timestamp
        Film film = season.getFilm();
        long publishedCount = episodeRepository.countByFilmIdAndStatus(film.getId(), EpisodeStatus.PUBLISHED);
        if (publishedCount > 0 && film.getReleaseStatus() == ReleaseStatus.UPCOMING) {
            film.setReleaseStatus(ReleaseStatus.ONGOING);
        }
        if (film.getTotalPlannedEpisodes() != null && publishedCount >= film.getTotalPlannedEpisodes()) {
            film.setReleaseStatus(ReleaseStatus.COMPLETED);
        }
        film.setUpdatedAt(LocalDateTime.now());
        filmRepository.save(film);
        syncAndEvict(film);

        auditLogService.record(staffId, isCreate ? "CREATE_EPISODE" : "UPDATE_EPISODE", "EPISODE", saved.getId(),
                "Tập " + saved.getEpisodeNumber() + " (" + saved.getTitle() + ") - " + film.getViTitle());

        return CatalogResponses.EpisodeResponse.builder()
                .id(saved.getId())
                .seasonId(seasonId)
                .episodeNumber(saved.getEpisodeNumber())
                .title(saved.getTitle())
                .durationMinutes(saved.getDurationMinutes())
                .airDate(saved.getAirDate())
                .status(saved.getStatus())
                .activeServerCount(streamingSourceRepository.countByEpisodeIdAndIsActiveTrue(saved.getId()))
                .build();
    }

    @Override
    @Transactional
    public void deleteEpisode(UUID episodeId, UUID staffId) {
        Episode ep = episodeRepository.findById(episodeId)
                .orElseThrow(() -> new AppException(ErrorCode.EPISODE_NOT_FOUND));
        episodeRepository.delete(ep);
        redisCacheClient.evictByPrefix("cache:homepage:");
        auditLogService.record(staffId, "DELETE_EPISODE", "EPISODE", episodeId,
                "Xóa tập " + ep.getEpisodeNumber() + " - " + ep.getTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.PlaybackResponse getAllMediaForStaff(UUID filmId, UUID episodeId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        List<StreamingSource> sources = episodeId != null
                ? streamingSourceRepository.findByEpisodeIdOrderByPriorityOrderAsc(episodeId)
                : streamingSourceRepository.findByFilmIdOrderByPriorityOrderAsc(filmId);
        List<Subtitle> subtitles = episodeId != null
                ? subtitleRepository.findByEpisodeIdOrderByIsDefaultDescLanguageLabelAsc(episodeId)
                : subtitleRepository.findByFilmIdOrderByIsDefaultDescLanguageLabelAsc(filmId);

        List<CatalogResponses.StreamingSourceResponse> sourceDtos = sources.stream()
                .map(domainMapper::toStreamingSourceResponse).toList();
        return CatalogResponses.PlaybackResponse.builder()
                .filmId(filmId)
                .episodeId(episodeId)
                .filmTitle(film.getViTitle())
                .playable(sources.stream().anyMatch(StreamingSource::getIsActive))
                .sources(sourceDtos)
                .sourcesByAudioVersion(sourceDtos.stream().collect(Collectors.groupingBy(
                        s -> s.getAudioVersion().name(), LinkedHashMap::new, Collectors.toList())))
                .subtitles(subtitles.stream().map(domainMapper::toSubtitleResponse).toList())
                .build();
    }

    @Override
    @Transactional
    public CatalogResponses.StreamingSourceResponse upsertStreamingSource(DomainRequests.StreamingSourceRequest req, UUID staffId) {
        if ((req.getFilmId() == null && req.getEpisodeId() == null)
                || (req.getFilmId() != null && req.getEpisodeId() != null)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Nguồn phát phải gắn với đúng một Phim lẻ hoặc một Tập phim");
        }
        String url = req.getStreamUrl().trim();
        if (!url.startsWith("https://") && !url.startsWith("http://localhost")) {
            throw new AppException(ErrorCode.INVALID_STREAM_URL);
        }

        boolean isCreate = req.getId() == null;
        StreamingSource source = isCreate
                ? new StreamingSource()
                : streamingSourceRepository.findById(req.getId())
                        .orElseThrow(() -> new AppException(ErrorCode.STREAM_SOURCE_NOT_FOUND));

        if (req.getFilmId() != null) {
            source.setFilm(filmRepository.findByIdAndIsDeletedFalse(req.getFilmId())
                    .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND)));
            source.setEpisode(null);
        } else {
            source.setEpisode(episodeRepository.findById(req.getEpisodeId())
                    .orElseThrow(() -> new AppException(ErrorCode.EPISODE_NOT_FOUND)));
            source.setFilm(null);
        }

        source.setAudioVersion(req.getAudioVersion());
        source.setServerLabel(req.getServerLabel().trim());
        source.setStreamUrl(url);
        source.setQualityTier(req.getQualityTier());
        source.setPriorityOrder(req.getPriorityOrder() != null ? req.getPriorityOrder() : 1);
        source.setIsActive(req.getIsActive() != null ? req.getIsActive() : true);

        StreamingSource saved = streamingSourceRepository.save(source);
        redisCacheClient.evictByPrefix("cache:homepage:");
        auditLogService.record(staffId, isCreate ? "ADD_STREAMING_SOURCE" : "UPDATE_STREAMING_SOURCE",
                "STREAMING_SOURCE", saved.getId(), saved.getServerLabel() + " (" + saved.getAudioVersion() + ")");
        return domainMapper.toStreamingSourceResponse(saved);
    }

    @Override
    @Transactional
    public void deleteStreamingSource(UUID sourceId, UUID staffId) {
        StreamingSource src = streamingSourceRepository.findById(sourceId)
                .orElseThrow(() -> new AppException(ErrorCode.STREAM_SOURCE_NOT_FOUND));
        streamingSourceRepository.delete(src);
        redisCacheClient.evictByPrefix("cache:homepage:");
        auditLogService.record(staffId, "DELETE_STREAMING_SOURCE", "STREAMING_SOURCE", sourceId,
                "Xóa nguồn phát " + src.getServerLabel());
    }

    @Override
    @Transactional
    public CatalogResponses.SubtitleResponse uploadSubtitle(
            UUID filmId, UUID episodeId, String languageLabel, Boolean isDefault, MultipartFile file, UUID staffId) {
        if ((filmId == null && episodeId == null) || (filmId != null && episodeId != null)) {
            throw new AppException(ErrorCode.INVALID_KEY, "Phụ đề phải gắn với một Phim lẻ hoặc một Tập phim");
        }
        if (file == null || file.isEmpty() || file.getSize() > 5L * 1024 * 1024) {
            throw new AppException(ErrorCode.INVALID_SUBTITLE_FILE);
        }
        String originalName = file.getOriginalFilename() != null ? file.getOriginalFilename().toLowerCase(Locale.ROOT) : "";
        String format;
        if (originalName.endsWith(".vtt")) format = "VTT";
        else if (originalName.endsWith(".srt")) format = "SRT";
        else throw new AppException(ErrorCode.INVALID_SUBTITLE_FILE);

        Film film = filmId != null ? filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND)) : null;
        Episode episode = episodeId != null ? episodeRepository.findById(episodeId)
                .orElseThrow(() -> new AppException(ErrorCode.EPISODE_NOT_FOUND)) : null;

        UUID folderFilmId = film != null ? film.getId() : episode.getSeason().getFilm().getId();
        String url = objectStorageClient.uploadFile("subtitles/" + folderFilmId, file);

        Subtitle sub = Subtitle.builder()
                .film(film)
                .episode(episode)
                .languageLabel(languageLabel != null && !languageLabel.isBlank() ? languageLabel.trim() : "Tiếng Việt")
                .fileUrl(url)
                .format(format)
                .isDefault(Boolean.TRUE.equals(isDefault))
                .build();
        Subtitle saved = subtitleRepository.save(sub);
        auditLogService.record(staffId, "UPLOAD_SUBTITLE", "SUBTITLE", saved.getId(),
                "Tải lên phụ đề " + saved.getLanguageLabel() + " (" + format + ")");
        return domainMapper.toSubtitleResponse(saved);
    }

    @Override
    @Transactional
    public void deleteSubtitle(UUID subtitleId, UUID staffId) {
        Subtitle sub = subtitleRepository.findById(subtitleId)
                .orElseThrow(() -> new AppException(ErrorCode.SUBTITLE_NOT_FOUND));
        objectStorageClient.deleteFile(sub.getFileUrl());
        subtitleRepository.delete(sub);
        auditLogService.record(staffId, "DELETE_SUBTITLE", "SUBTITLE", subtitleId,
                "Xóa phụ đề " + sub.getLanguageLabel());
    }

    private void syncAndEvict(Film film) {
        searchSyncService.syncFilmDocument(film);
        redisCacheClient.evictByPrefix("cache:homepage:");
        redisCacheClient.evictByPrefix("cache:taxonomies:");
    }
}
