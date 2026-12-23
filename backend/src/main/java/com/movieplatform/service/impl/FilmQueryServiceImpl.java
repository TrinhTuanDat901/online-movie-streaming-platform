package com.movieplatform.service.impl;

import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.client.SearchEngineClient;
import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.*;
import com.movieplatform.enums.*;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.*;
import com.movieplatform.service.FilmQueryService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FilmQueryServiceImpl implements FilmQueryService {

    private final FilmRepository filmRepository;
    private final FilmKeysetRepository filmKeysetRepository;
    private final SeasonRepository seasonRepository;
    private final EpisodeRepository episodeRepository;
    private final StreamingSourceRepository streamingSourceRepository;
    private final HomepageBannerRepository homepageBannerRepository;
    private final GenreRepository genreRepository;
    private final CountryRepository countryRepository;
    private final TopicRepository topicRepository;
    private final PersonRepository personRepository;
    private final FilmCreditRepository filmCreditRepository;
    private final RatingRepository ratingRepository;
    private final CommentRepository commentRepository;
    private final FavoriteRepository favoriteRepository;
    private final RedisCacheClient redisCacheClient;
    private final SearchEngineClient searchEngineClient;
    private final DomainMapper domainMapper;
    private final CursorCodec cursorCodec;

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.HomepageResponse getHomepage() {
        return redisCacheClient.get("cache:homepage:full", CatalogResponses.HomepageResponse.class)
                .orElseGet(this::buildAndCacheHomepage);
    }

    private CatalogResponses.HomepageResponse buildAndCacheHomepage() {
        LocalDateTime now = LocalDateTime.now();
        List<CatalogResponses.BannerResponse> banners = homepageBannerRepository
                .findByIsActiveTrueOrderByDisplayOrderAsc().stream()
                .filter(b -> b.getFilm().getVisibility() == Visibility.PUBLISHED && !Boolean.TRUE.equals(b.getFilm().getIsDeleted()))
                .filter(b -> (b.getStartAt() == null || !b.getStartAt().isAfter(now))
                        && (b.getEndAt() == null || !b.getEndAt().isBefore(now)))
                .map(this::mapBanner)
                .toList();

        List<CatalogResponses.TaxonomyResponse> featuredTopics = topicRepository
                .findByIsHiddenFalseOrderByDisplayOrderAscNameAsc().stream()
                .map(t -> {
                    CatalogResponses.TaxonomyResponse dto = domainMapper.toTopicResponse(t);
                    dto.setFilmCount(filmRepository.countPublishedByTopicId(t.getId()));
                    return dto;
                })
                .toList();

        List<Film> allPublished = filmRepository.findByVisibilityAndIsDeletedFalse(Visibility.PUBLISHED);

        List<CatalogResponses.HomepageSection> carousels = new ArrayList<>();

        List<CatalogResponses.FilmSummaryResponse> newlyUpdated = allPublished.stream()
                .sorted(Comparator.comparing(Film::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(12)
                .map(this::mapToSummary)
                .toList();
        if (!newlyUpdated.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("newly-updated")
                    .title("Phim Mới Cập Nhật")
                    .linkUrl("/danh-muc?sort=updated")
                    .films(newlyUpdated)
                    .build());
        }

        List<CatalogResponses.FilmSummaryResponse> koreanSeries = filterByCountry(allPublished, "han-quoc", FilmFormat.SERIES);
        if (!koreanSeries.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("korean-series")
                    .title("Phim Hàn Quốc Mới")
                    .linkUrl("/quoc-gia/han-quoc")
                    .films(koreanSeries)
                    .build());
        }

        List<CatalogResponses.FilmSummaryResponse> chineseSeries = filterByCountry(allPublished, "trung-quoc", FilmFormat.SERIES);
        if (!chineseSeries.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("chinese-series")
                    .title("Phim Trung Quốc Đặc Sắc")
                    .linkUrl("/quoc-gia/trung-quoc")
                    .films(chineseSeries)
                    .build());
        }

        List<CatalogResponses.FilmSummaryResponse> usUkFilms = filterByCountry(allPublished, "au-my", null);
        if (!usUkFilms.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("us-uk")
                    .title("Bom Tấn Âu Mỹ")
                    .linkUrl("/quoc-gia/au-my")
                    .films(usUkFilms)
                    .build());
        }

        List<CatalogResponses.FilmSummaryResponse> singleMovies = allPublished.stream()
                .filter(f -> f.getFormat() == FilmFormat.MOVIE)
                .sorted(Comparator.comparing(Film::getViewCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(12)
                .map(this::mapToSummary)
                .toList();
        if (!singleMovies.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("phim-le")
                    .title("Phim Lẻ Chiếu Rạp Tuyển Chọn")
                    .linkUrl("/phim-le")
                    .films(singleMovies)
                    .build());
        }

        List<CatalogResponses.FilmSummaryResponse> seriesList = allPublished.stream()
                .filter(f -> f.getFormat() == FilmFormat.SERIES)
                .sorted(Comparator.comparing(Film::getViewCount, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(12)
                .map(this::mapToSummary)
                .toList();
        if (!seriesList.isEmpty()) {
            carousels.add(CatalogResponses.HomepageSection.builder()
                    .key("phim-bo")
                    .title("Phim Bộ Đang Gây Sốt")
                    .linkUrl("/phim-bo")
                    .films(seriesList)
                    .build());
        }

        List<CatalogResponses.RankingItem> topTrending = new ArrayList<>();
        List<Film> topViewed = filmRepository.findTop10ByVisibilityAndIsDeletedFalseOrderByViewCountDesc(Visibility.PUBLISHED);
        for (int i = 0; i < Math.min(5, topViewed.size()); i++) {
            Film f = topViewed.get(i);
            topTrending.add(CatalogResponses.RankingItem.builder()
                    .rank(i + 1)
                    .id(f.getId())
                    .slug(f.getSlug())
                    .title(f.getViTitle())
                    .subtitle(f.getOriginalTitle())
                    .posterUrl(f.getPosterUrl())
                    .metricValue(f.getViewCount())
                    .metricLabel(String.format("%,d lượt xem", f.getViewCount()))
                    .build());
        }

        List<CatalogResponses.RankingItem> topCommented = buildRankingFromAggregation(
                commentRepository.findTopCommentedFilmIds(Limit.of(5)), "bình luận", topViewed);

        List<CatalogResponses.RankingItem> topFavorited = buildRankingFromAggregation(
                favoriteRepository.findTopFavoritedFilmIds(Limit.of(5)), "yêu thích", topViewed);

        List<CatalogResponses.TaxonomyResponse> hotGenres = genreRepository
                .findByIsHiddenFalseOrderByDisplayOrderAscNameAsc().stream()
                .map(g -> {
                    CatalogResponses.TaxonomyResponse dto = domainMapper.toGenreResponse(g);
                    dto.setFilmCount(filmRepository.countPublishedByGenreId(g.getId()));
                    return dto;
                })
                .sorted(Comparator.comparing(CatalogResponses.TaxonomyResponse::getFilmCount, Comparator.reverseOrder()))
                .limit(8)
                .toList();

        CatalogResponses.HomepageResponse response = CatalogResponses.HomepageResponse.builder()
                .heroBanners(banners)
                .featuredTopics(featuredTopics)
                .carousels(carousels)
                .topTrending(topTrending)
                .topCommented(topCommented)
                .topFavorited(topFavorited)
                .hotGenres(hotGenres)
                .build();

        redisCacheClient.set("cache:homepage:full", response, 300);
        return response;
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.TaxonomyTreeResponse getTaxonomyTree(String type) {
        String cacheKey = "cache:taxonomies:" + (type == null ? "all" : type.toLowerCase(Locale.ROOT));
        return redisCacheClient.get(cacheKey, CatalogResponses.TaxonomyTreeResponse.class)
                .orElseGet(() -> {
                    List<CatalogResponses.TaxonomyResponse> genres = (type == null || type.equalsIgnoreCase("genre") || type.equalsIgnoreCase("genres"))
                            ? genreRepository.findByIsHiddenFalseOrderByDisplayOrderAscNameAsc().stream()
                                    .map(g -> {
                                        CatalogResponses.TaxonomyResponse r = domainMapper.toGenreResponse(g);
                                        r.setFilmCount(filmRepository.countPublishedByGenreId(g.getId()));
                                        return r;
                                    }).toList()
                            : List.of();
                    List<CatalogResponses.TaxonomyResponse> countries = (type == null || type.equalsIgnoreCase("country") || type.equalsIgnoreCase("countries"))
                            ? countryRepository.findByIsHiddenFalseOrderByDisplayOrderAscNameAsc().stream()
                                    .map(c -> {
                                        CatalogResponses.TaxonomyResponse r = domainMapper.toCountryResponse(c);
                                        r.setFilmCount(filmRepository.countPublishedByCountryId(c.getId()));
                                        return r;
                                    }).toList()
                            : List.of();
                    List<CatalogResponses.TaxonomyResponse> topics = (type == null || type.equalsIgnoreCase("topic") || type.equalsIgnoreCase("topics"))
                            ? topicRepository.findByIsHiddenFalseOrderByDisplayOrderAscNameAsc().stream()
                                    .map(t -> {
                                        CatalogResponses.TaxonomyResponse r = domainMapper.toTopicResponse(t);
                                        r.setFilmCount(filmRepository.countPublishedByTopicId(t.getId()));
                                        return r;
                                    }).toList()
                            : List.of();

                    CatalogResponses.TaxonomyTreeResponse tree = CatalogResponses.TaxonomyTreeResponse.builder()
                            .genres(genres)
                            .countries(countries)
                            .topics(topics)
                            .build();
                    redisCacheClient.set(cacheKey, tree, 300);
                    return tree;
                });
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<CatalogResponses.FilmSummaryResponse> listFilms(
            DomainRequests.FilmFilterRequest filter, String cursor, Integer size, CursorDirection direction) {
        DomainRequests.FilmFilterRequest f = filter != null ? filter : new DomainRequests.FilmFilterRequest();
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_CATALOG_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        String sortKey = normalizeSortKey(f.getSort());
        CursorPayload payload = cursorCodec.decode(cursor, sortKey);

        List<Film> fetched = filmKeysetRepository.fetchPublicCatalogKeyset(f, sortKey, payload, dir, pageSize + 1);
        Function<Film, Object> valueExtractor = switch (sortKey) {
            case "views" -> Film::getViewCount;
            case "rating" -> Film::getAverageRating;
            case "year" -> film -> film.getReleaseYear() != null ? film.getReleaseYear() : 0;
            default -> Film::getUpdatedAt;
        };

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, sortKey,
                valueExtractor, Film::getId, this::mapToSummary);
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.SearchResponse searchAndFilter(
            String keyword, DomainRequests.FilmFilterRequest filter, String cursor, Integer size, CursorDirection direction) {
        String cleanKeyword = keyword == null ? "" : keyword.trim();
        if (cleanKeyword.isEmpty()) {
            return CatalogResponses.SearchResponse.builder()
                    .keyword("")
                    .films(listFilms(filter, cursor, size, direction))
                    .people(List.of())
                    .build();
        }

        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_CATALOG_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, "search");

        List<UUID> matchedFilmIds = searchEngineClient.searchFilmIds(cleanKeyword);
        Map<UUID, Film> filmMap = filmRepository.findAllById(matchedFilmIds).stream()
                .filter(f -> f.getVisibility() == Visibility.PUBLISHED && !Boolean.TRUE.equals(f.getIsDeleted()))
                .collect(Collectors.toMap(Film::getId, film -> film));

        List<CatalogResponses.FilmSummaryResponse> ranked = matchedFilmIds.stream()
                .map(filmMap::get)
                .filter(Objects::nonNull)
                .filter(film -> matchesFilter(film, filter))
                .map(this::mapToSummary)
                .filter(summary -> filter == null || filter.getAudioVersion() == null
                        || summary.getAudioVersions().contains(filter.getAudioVersion().name()))
                .toList();

        record RankedEntry(int rankIdx, CatalogResponses.FilmSummaryResponse item) {}
        List<RankedEntry> entries = new ArrayList<>(ranked.size());
        for (int i = 0; i < ranked.size(); i++) {
            entries.add(new RankedEntry(i, ranked.get(i)));
        }

        List<RankedEntry> fetched;
        if (payload == null) {
            fetched = entries.stream().limit(pageSize + 1L).toList();
        } else {
            int anchorRank = cursorCodec.asInteger(payload);
            if (dir == CursorDirection.PREV) {
                List<RankedEntry> before = new ArrayList<>();
                for (int i = entries.size() - 1; i >= 0; i--) {
                    if (entries.get(i).rankIdx() < anchorRank) {
                        before.add(entries.get(i));
                        if (before.size() == pageSize + 1) break;
                    }
                }
                fetched = before;
            } else {
                fetched = entries.stream()
                        .filter(e -> e.rankIdx() > anchorRank)
                        .limit(pageSize + 1L)
                        .toList();
            }
        }

        CursorPageResponse<CatalogResponses.FilmSummaryResponse> filmCursorPage = cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, "search",
                RankedEntry::rankIdx, e -> e.item().getId(), RankedEntry::item);

        List<UUID> personIds = searchEngineClient.searchPersonIds(cleanKeyword);
        List<CatalogResponses.PersonResponse> people = personRepository.findAllById(personIds).stream()
                .map(p -> {
                    CatalogResponses.PersonResponse dto = domainMapper.toPersonResponse(p);
                    dto.setFilmCount(filmCreditRepository.countByPersonId(p.getId()));
                    return dto;
                })
                .toList();

        return CatalogResponses.SearchResponse.builder()
                .keyword(cleanKeyword)
                .films(filmCursorPage)
                .people(people)
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogResponses.SuggestionDto> autocomplete(String keyword, int limit) {
        String clean = keyword == null ? "" : keyword.trim();
        if (clean.isEmpty()) return List.of();
        int cap = Math.min(Math.max(limit, 1), 12);

        List<CatalogResponses.SuggestionDto> suggestions = new ArrayList<>();
        List<UUID> filmIds = searchEngineClient.searchFilmIds(clean);
        Map<UUID, Film> filmMap = filmRepository.findAllById(filmIds).stream()
                .filter(f -> f.getVisibility() == Visibility.PUBLISHED && !Boolean.TRUE.equals(f.getIsDeleted()))
                .collect(Collectors.toMap(Film::getId, f -> f));

        for (UUID fid : filmIds) {
            Film f = filmMap.get(fid);
            if (f != null && suggestions.size() < cap - 2) {
                suggestions.add(CatalogResponses.SuggestionDto.builder()
                        .id(f.getId())
                        .type("FILM")
                        .title(f.getViTitle())
                        .subtitle(f.getOriginalTitle())
                        .slug(f.getSlug())
                        .imageUrl(f.getPosterUrl())
                        .releaseYear(f.getReleaseYear())
                        .qualityBadge(f.getQualityBadge())
                        .build());
            }
        }

        List<UUID> personIds = searchEngineClient.searchPersonIds(clean);
        for (Person p : personRepository.findAllById(personIds)) {
            if (suggestions.size() >= cap) break;
            suggestions.add(CatalogResponses.SuggestionDto.builder()
                    .id(p.getId())
                    .type("PERSON")
                    .title(p.getFullName())
                    .subtitle(p.getOriginalName() != null ? p.getOriginalName() : p.getRoleType().name())
                    .imageUrl(p.getPortraitUrl())
                    .build());
        }
        return suggestions;
    }

    @Override
    @Transactional
    public CatalogResponses.FilmDetailResponse getFilmDetail(String slug) {
        Film film = filmRepository.findBySlugAndVisibilityAndIsDeletedFalse(slug, Visibility.PUBLISHED)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        film.setViewCount(film.getViewCount() + 1);
        filmRepository.save(film);

        return buildFilmDetail(film, true);
    }

    public CatalogResponses.FilmDetailResponse buildFilmDetail(Film film, boolean publicOnlyEpisodes) {
        List<Season> seasons = seasonRepository.findByFilmIdOrderBySeasonNumberAsc(film.getId());
        List<CatalogResponses.SeasonResponse> seasonDtos = seasons.stream().map(s -> {
            List<Episode> eps = publicOnlyEpisodes
                    ? episodeRepository.findBySeasonIdAndStatusOrderByEpisodeNumberAsc(s.getId(), EpisodeStatus.PUBLISHED)
                    : episodeRepository.findBySeasonIdOrderByEpisodeNumberAsc(s.getId());
            List<CatalogResponses.EpisodeResponse> epDtos = eps.stream()
                    .map(e -> CatalogResponses.EpisodeResponse.builder()
                            .id(e.getId())
                            .seasonId(s.getId())
                            .episodeNumber(e.getEpisodeNumber())
                            .title(e.getTitle())
                            .durationMinutes(e.getDurationMinutes())
                            .airDate(e.getAirDate())
                            .status(e.getStatus())
                            .activeServerCount(streamingSourceRepository.countByEpisodeIdAndIsActiveTrue(e.getId()))
                            .build())
                    .toList();
            return CatalogResponses.SeasonResponse.builder()
                    .id(s.getId())
                    .filmId(film.getId())
                    .seasonNumber(s.getSeasonNumber())
                    .title(s.getTitle())
                    .releaseYear(s.getReleaseYear())
                    .episodes(epDtos)
                    .build();
        }).toList();

        List<CatalogResponses.FilmCreditResponse> credits = filmCreditRepository
                .findByFilmIdOrderByBillingOrderAsc(film.getId()).stream()
                .map(c -> CatalogResponses.FilmCreditResponse.builder()
                        .personId(c.getPerson().getId())
                        .fullName(c.getPerson().getFullName())
                        .originalName(c.getPerson().getOriginalName())
                        .portraitUrl(c.getPerson().getPortraitUrl())
                        .role(c.getId().getRole())
                        .characterName(c.getCharacterName())
                        .billingOrder(c.getBillingOrder())
                        .build())
                .toList();

        long publishedEpisodes = episodeRepository.countByFilmIdAndStatus(film.getId(), EpisodeStatus.PUBLISHED);
        boolean hasActiveStream = streamingSourceRepository.countAllActiveForFilm(film.getId()) > 0;

        Set<UUID> genreIds = film.getGenres().stream().map(Genre::getId).collect(Collectors.toSet());
        List<CatalogResponses.FilmSummaryResponse> recommended = filmRepository
                .findByVisibilityAndIsDeletedFalse(Visibility.PUBLISHED).stream()
                .filter(other -> !other.getId().equals(film.getId()))
                .sorted(Comparator.comparingLong((Film other) -> other.getGenres().stream()
                        .filter(g -> genreIds.contains(g.getId())).count()).reversed()
                        .thenComparing(Film::getViewCount, Comparator.reverseOrder()))
                .limit(6)
                .map(this::mapToSummary)
                .toList();

        return CatalogResponses.FilmDetailResponse.builder()
                .id(film.getId())
                .viTitle(film.getViTitle())
                .originalTitle(film.getOriginalTitle())
                .slug(film.getSlug())
                .format(film.getFormat())
                .synopsis(film.getSynopsis())
                .releaseYear(film.getReleaseYear())
                .durationMinutes(film.getDurationMinutes())
                .ageRating(normalizeAgeRatingDisplay(film.getAgeRating()))
                .qualityBadge(film.getQualityBadge())
                .releaseStatus(film.getReleaseStatus())
                .totalPlannedEpisodes(film.getTotalPlannedEpisodes())
                .publishedEpisodeCount(publishedEpisodes)
                .episodeProgressBadge(formatProgressBadge(film, publishedEpisodes))
                .visibility(film.getVisibility())
                .posterUrl(film.getPosterUrl())
                .backdropUrl(film.getBackdropUrl())
                .trailerUrl(film.getTrailerUrl())
                .averageRating(film.getAverageRating())
                .ratingCount(ratingRepository.countByFilmId(film.getId()))
                .viewCount(film.getViewCount())
                .hasActiveStream(hasActiveStream)
                .audioVersions(streamingSourceRepository.findActiveAudioVersionsByFilmId(film.getId()).stream().map(Enum::name).toList())
                .genres(film.getGenres().stream().map(domainMapper::toGenreResponse).toList())
                .countries(film.getCountries().stream().map(domainMapper::toCountryResponse).toList())
                .topics(film.getTopics().stream().map(domainMapper::toTopicResponse).toList())
                .credits(credits)
                .seasons(seasonDtos)
                .recommendedFilms(recommended)
                .createdAt(film.getCreatedAt())
                .updatedAt(film.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public CatalogResponses.PersonFilmographyResponse getPersonFilmography(UUID personId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new AppException(ErrorCode.PERSON_NOT_FOUND));

        List<CatalogResponses.PersonFilmographyItem> items = filmCreditRepository
                .findByPersonIdOrderByBillingOrderAsc(personId).stream()
                .filter(c -> c.getFilm().getVisibility() == Visibility.PUBLISHED && !Boolean.TRUE.equals(c.getFilm().getIsDeleted()))
                .map(c -> CatalogResponses.PersonFilmographyItem.builder()
                        .film(mapToSummary(c.getFilm()))
                        .role(c.getId().getRole())
                        .characterName(c.getCharacterName())
                        .build())
                .toList();

        CatalogResponses.PersonResponse pDto = domainMapper.toPersonResponse(person);
        pDto.setFilmCount((long) items.size());

        return CatalogResponses.PersonFilmographyResponse.builder()
                .person(pDto)
                .credits(items)
                .build();
    }

    @Override
    public CatalogResponses.FilmSummaryResponse mapToSummary(Film film) {
        long publishedEpisodes = film.getFormat() == FilmFormat.SERIES
                ? episodeRepository.countByFilmIdAndStatus(film.getId(), EpisodeStatus.PUBLISHED)
                : 0L;
        List<String> audioVersions = streamingSourceRepository.findActiveAudioVersionsByFilmId(film.getId())
                .stream().map(Enum::name).toList();

        return CatalogResponses.FilmSummaryResponse.builder()
                .id(film.getId())
                .viTitle(film.getViTitle())
                .originalTitle(film.getOriginalTitle())
                .slug(film.getSlug())
                .format(film.getFormat())
                .releaseYear(film.getReleaseYear())
                .durationMinutes(film.getDurationMinutes())
                .ageRating(normalizeAgeRatingDisplay(film.getAgeRating()))
                .qualityBadge(film.getQualityBadge())
                .releaseStatus(film.getReleaseStatus())
                .totalPlannedEpisodes(film.getTotalPlannedEpisodes())
                .publishedEpisodeCount(publishedEpisodes)
                .episodeProgressBadge(formatProgressBadge(film, publishedEpisodes))
                .visibility(film.getVisibility())
                .posterUrl(film.getPosterUrl())
                .backdropUrl(film.getBackdropUrl())
                .averageRating(film.getAverageRating())
                .viewCount(film.getViewCount())
                .audioVersions(audioVersions)
                .genres(film.getGenres().stream().map(domainMapper::toGenreResponse).toList())
                .countries(film.getCountries().stream().map(domainMapper::toCountryResponse).toList())
                .topics(film.getTopics().stream().map(domainMapper::toTopicResponse).toList())
                .updatedAt(film.getUpdatedAt())
                .build();
    }

    private CatalogResponses.BannerResponse mapBanner(HomepageBanner b) {
        Film f = b.getFilm();
        return CatalogResponses.BannerResponse.builder()
                .id(b.getId())
                .filmId(f.getId())
                .filmSlug(f.getSlug())
                .filmViTitle(f.getViTitle())
                .filmOriginalTitle(f.getOriginalTitle())
                .filmSynopsis(f.getSynopsis())
                .qualityBadge(f.getQualityBadge())
                .ageRating(normalizeAgeRatingDisplay(f.getAgeRating()))
                .releaseYear(f.getReleaseYear())
                .format(f.getFormat())
                .averageRating(f.getAverageRating())
                .audioVersions(streamingSourceRepository.findActiveAudioVersionsByFilmId(f.getId()).stream().map(Enum::name).toList())
                .genreNames(f.getGenres().stream().map(Genre::getName).toList())
                .tagline(b.getTagline())
                .bannerImageUrl(b.getBannerImageUrl())
                .displayOrder(b.getDisplayOrder())
                .startAt(b.getStartAt())
                .endAt(b.getEndAt())
                .isActive(b.getIsActive())
                .build();
    }

    private List<CatalogResponses.FilmSummaryResponse> filterByCountry(List<Film> films, String countrySlug, FilmFormat format) {
        return films.stream()
                .filter(f -> format == null || f.getFormat() == format)
                .filter(f -> f.getCountries().stream().anyMatch(c -> countrySlug.equalsIgnoreCase(c.getSlug())))
                .sorted(Comparator.comparing(Film::getUpdatedAt, Comparator.nullsLast(Comparator.reverseOrder())))
                .limit(12)
                .map(this::mapToSummary)
                .toList();
    }

    private List<CatalogResponses.RankingItem> buildRankingFromAggregation(List<Object[]> rows, String unit, List<Film> fallbackFilms) {
        List<CatalogResponses.RankingItem> items = new ArrayList<>();
        Set<UUID> seen = new HashSet<>();
        int rank = 1;
        for (Object[] row : rows) {
            UUID fid = (UUID) row[0];
            long count = ((Number) row[1]).longValue();
            Film film = filmRepository.findById(fid).orElse(null);
            if (film != null && seen.add(fid)) {
                items.add(CatalogResponses.RankingItem.builder()
                        .rank(rank++)
                        .id(film.getId())
                        .slug(film.getSlug())
                        .title(film.getViTitle())
                        .subtitle(film.getOriginalTitle())
                        .posterUrl(film.getPosterUrl())
                        .metricValue(count)
                        .metricLabel(count + " " + unit)
                        .build());
            }
        }
        for (Film f : fallbackFilms) {
            if (items.size() >= 5) break;
            if (seen.add(f.getId())) {
                items.add(CatalogResponses.RankingItem.builder()
                        .rank(rank++)
                        .id(f.getId())
                        .slug(f.getSlug())
                        .title(f.getViTitle())
                        .subtitle(f.getOriginalTitle())
                        .posterUrl(f.getPosterUrl())
                        .metricValue(0L)
                        .metricLabel("Nổi bật")
                        .build());
            }
        }
        return items;
    }

    private boolean matchesFilter(Film f, DomainRequests.FilmFilterRequest filter) {
        if (filter == null) return true;
        if (filter.getFormat() != null && f.getFormat() != filter.getFormat()) return false;
        if (filter.getYear() != null && !Objects.equals(f.getReleaseYear(), filter.getYear())) return false;
        if (filter.getAgeRating() != null && !filter.getAgeRating().isBlank()) {
            List<String> aliases = FilmKeysetRepository.expandAgeRatingAliases(filter.getAgeRating());
            if (f.getAgeRating() == null || aliases.stream().noneMatch(a -> a.equalsIgnoreCase(f.getAgeRating()))) {
                return false;
            }
        }
        if (filter.getGenre() != null && !filter.getGenre().isBlank()
                && f.getGenres().stream().noneMatch(g -> g.getSlug().equalsIgnoreCase(filter.getGenre()))) return false;
        if (filter.getCountry() != null && !filter.getCountry().isBlank()
                && f.getCountries().stream().noneMatch(c -> c.getSlug().equalsIgnoreCase(filter.getCountry()))) return false;
        if (filter.getTopic() != null && !filter.getTopic().isBlank()
                && f.getTopics().stream().noneMatch(t -> t.getSlug().equalsIgnoreCase(filter.getTopic()))) return false;
        return true;
    }

    private String normalizeSortKey(String sortParam) {
        if (sortParam == null) return "updated";
        return switch (sortParam.trim().toLowerCase(Locale.ROOT)) {
            case "year" -> "year";
            case "rating" -> "rating";
            case "views" -> "views";
            default -> "updated";
        };
    }

    public static String normalizeAgeRatingDisplay(String raw) {
        if (raw == null || raw.isBlank()) return null;
        return switch (raw.trim().toUpperCase(Locale.ROOT)) {
            case "P" -> "Mọi độ tuổi";
            case "T13" -> "13+";
            case "T16" -> "16+";
            case "T18" -> "18+";
            default -> raw.trim();
        };
    }

    private String formatProgressBadge(Film film, long publishedEpisodes) {
        if (film.getFormat() == FilmFormat.MOVIE) {
            return film.getReleaseStatus() == ReleaseStatus.UPCOMING ? "Sắp chiếu" : "Full";
        }
        if (film.getReleaseStatus() == ReleaseStatus.UPCOMING || publishedEpisodes == 0) {
            return "Sắp chiếu";
        }
        if (film.getTotalPlannedEpisodes() != null && film.getTotalPlannedEpisodes() > 0) {
            if (film.getReleaseStatus() == ReleaseStatus.COMPLETED || publishedEpisodes >= film.getTotalPlannedEpisodes()) {
                return "Hoàn tất (" + publishedEpisodes + "/" + film.getTotalPlannedEpisodes() + ")";
            }
            return "Tập " + publishedEpisodes + "/" + film.getTotalPlannedEpisodes();
        }
        return "Tập " + publishedEpisodes;
    }
}
