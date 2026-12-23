package com.movieplatform.service.impl;

import com.movieplatform.client.ObjectStorageClient;
import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.*;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.*;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.SearchSyncService;
import com.movieplatform.service.TaxonomyMerchandisingService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Limit;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class TaxonomyMerchandisingServiceImpl implements TaxonomyMerchandisingService {

    private final GenreRepository genreRepository;
    private final CountryRepository countryRepository;
    private final TopicRepository topicRepository;
    private final HomepageBannerRepository homepageBannerRepository;
    private final PersonRepository personRepository;
    private final FilmCreditRepository filmCreditRepository;
    private final FilmRepository filmRepository;
    private final ObjectStorageClient objectStorageClient;
    private final RedisCacheClient redisCacheClient;
    private final SearchSyncService searchSyncService;
    private final AuditLogService auditLogService;
    private final DomainMapper domainMapper;
    private final CursorCodec cursorCodec;

    private static final String PERSON_SORT_KEY = "created";

    @Override
    @Transactional(readOnly = true)
    public List<CatalogResponses.TaxonomyResponse> listTaxonomies(String type) {
        return switch (normalizeType(type)) {
            case "genres" -> genreRepository.findAllByOrderByDisplayOrderAscNameAsc().stream().map(g -> {
                CatalogResponses.TaxonomyResponse r = domainMapper.toGenreResponse(g);
                r.setFilmCount(filmRepository.countAnyByGenreId(g.getId()));
                return r;
            }).toList();
            case "countries" -> countryRepository.findAllByOrderByDisplayOrderAscNameAsc().stream().map(c -> {
                CatalogResponses.TaxonomyResponse r = domainMapper.toCountryResponse(c);
                r.setFilmCount(filmRepository.countAnyByCountryId(c.getId()));
                return r;
            }).toList();
            case "topics" -> topicRepository.findAllByOrderByDisplayOrderAscNameAsc().stream().map(t -> {
                CatalogResponses.TaxonomyResponse r = domainMapper.toTopicResponse(t);
                r.setFilmCount(filmRepository.countAnyByTopicId(t.getId()));
                return r;
            }).toList();
            default -> throw new AppException(ErrorCode.INVALID_KEY, "Loại danh mục không hợp lệ: " + type);
        };
    }

    @Override
    @Transactional
    public CatalogResponses.TaxonomyResponse saveTaxonomy(String type, UUID id, DomainRequests.TaxonomyRequest req, UUID staffId) {
        String kind = normalizeType(type);
        String name = req.getName().trim();
        String slug = req.getSlug().trim().toLowerCase(Locale.ROOT);
        int order = req.getDisplayOrder() != null ? req.getDisplayOrder() : 0;
        boolean hidden = Boolean.TRUE.equals(req.getIsHidden());

        CatalogResponses.TaxonomyResponse result;
        switch (kind) {
            case "genres" -> {
                Genre g = id == null ? new Genre() : genreRepository.findById(id)
                        .orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (id == null && (genreRepository.existsBySlug(slug) || genreRepository.existsByNameIgnoreCase(name))) {
                    throw new AppException(ErrorCode.TAXONOMY_DUPLICATE);
                }
                g.setName(name); g.setSlug(slug); g.setDescription(req.getDescription());
                g.setDisplayOrder(order); g.setIsHidden(hidden);
                Genre saved = genreRepository.save(g);
                result = domainMapper.toGenreResponse(saved);
                result.setFilmCount(filmRepository.countAnyByGenreId(saved.getId()));
                auditLogService.record(staffId, id == null ? "CREATE_GENRE" : "UPDATE_GENRE", "GENRE", saved.getId(), name);
            }
            case "countries" -> {
                Country c = id == null ? new Country() : countryRepository.findById(id)
                        .orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (id == null && (countryRepository.existsBySlug(slug) || countryRepository.existsByNameIgnoreCase(name))) {
                    throw new AppException(ErrorCode.TAXONOMY_DUPLICATE);
                }
                c.setName(name); c.setSlug(slug); c.setDescription(req.getDescription());
                c.setDisplayOrder(order); c.setIsHidden(hidden);
                Country saved = countryRepository.save(c);
                result = domainMapper.toCountryResponse(saved);
                result.setFilmCount(filmRepository.countAnyByCountryId(saved.getId()));
                auditLogService.record(staffId, id == null ? "CREATE_COUNTRY" : "UPDATE_COUNTRY", "COUNTRY", saved.getId(), name);
            }
            case "topics" -> {
                Topic t = id == null ? new Topic() : topicRepository.findById(id)
                        .orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (id == null && (topicRepository.existsBySlug(slug) || topicRepository.existsByNameIgnoreCase(name))) {
                    throw new AppException(ErrorCode.TAXONOMY_DUPLICATE);
                }
                t.setName(name); t.setSlug(slug); t.setDescription(req.getDescription());
                t.setDisplayOrder(order); t.setIsHidden(hidden);
                Topic saved = topicRepository.save(t);
                result = domainMapper.toTopicResponse(saved);
                result.setFilmCount(filmRepository.countAnyByTopicId(saved.getId()));
                auditLogService.record(staffId, id == null ? "CREATE_TOPIC" : "UPDATE_TOPIC", "TOPIC", saved.getId(), name);
            }
            default -> throw new AppException(ErrorCode.INVALID_KEY, "Loại danh mục không hợp lệ");
        }
        evictCatalogCaches();
        return result;
    }

    @Override
    @Transactional
    public void deleteTaxonomy(String type, UUID id, UUID staffId) {
        String kind = normalizeType(type);
        switch (kind) {
            case "genres" -> {
                Genre g = genreRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (filmRepository.countAnyByGenreId(id) > 0) throw new AppException(ErrorCode.TAXONOMY_IN_USE);
                genreRepository.delete(g);
                auditLogService.record(staffId, "DELETE_GENRE", "GENRE", id, "Xóa thể loại " + g.getName());
            }
            case "countries" -> {
                Country c = countryRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (filmRepository.countAnyByCountryId(id) > 0) throw new AppException(ErrorCode.TAXONOMY_IN_USE);
                countryRepository.delete(c);
                auditLogService.record(staffId, "DELETE_COUNTRY", "COUNTRY", id, "Xóa quốc gia " + c.getName());
            }
            case "topics" -> {
                Topic t = topicRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.TAXONOMY_NOT_FOUND));
                if (filmRepository.countAnyByTopicId(id) > 0) throw new AppException(ErrorCode.TAXONOMY_IN_USE);
                topicRepository.delete(t);
                auditLogService.record(staffId, "DELETE_TOPIC", "TOPIC", id, "Xóa chủ đề " + t.getName());
            }
            default -> throw new AppException(ErrorCode.INVALID_KEY);
        }
        evictCatalogCaches();
    }

    @Override
    @Transactional(readOnly = true)
    public List<CatalogResponses.BannerResponse> listAllBanners() {
        return homepageBannerRepository.findAllByOrderByDisplayOrderAsc().stream()
                .map(b -> CatalogResponses.BannerResponse.builder()
                        .id(b.getId())
                        .filmId(b.getFilm().getId())
                        .filmSlug(b.getFilm().getSlug())
                        .filmViTitle(b.getFilm().getViTitle())
                        .filmOriginalTitle(b.getFilm().getOriginalTitle())
                        .qualityBadge(b.getFilm().getQualityBadge())
                        .releaseYear(b.getFilm().getReleaseYear())
                        .tagline(b.getTagline())
                        .bannerImageUrl(b.getBannerImageUrl())
                        .displayOrder(b.getDisplayOrder())
                        .startAt(b.getStartAt())
                        .endAt(b.getEndAt())
                        .isActive(b.getIsActive())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public CatalogResponses.BannerResponse saveBanner(UUID id, DomainRequests.BannerRequest req, MultipartFile bannerFile, UUID staffId) {
        Film film = filmRepository.findByIdAndIsDeletedFalse(req.getFilmId())
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        HomepageBanner banner = id == null
                ? new HomepageBanner()
                : homepageBannerRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.BANNER_NOT_FOUND));

        banner.setFilm(film);
        banner.setTagline(req.getTagline());
        banner.setDisplayOrder(req.getDisplayOrder() != null ? req.getDisplayOrder() : 0);
        banner.setStartAt(req.getStartAt());
        banner.setEndAt(req.getEndAt());
        banner.setIsActive(req.getIsActive() != null ? req.getIsActive() : true);

        if (bannerFile != null && !bannerFile.isEmpty()) {
            banner.setBannerImageUrl(objectStorageClient.uploadFile("media/banners", bannerFile));
        } else if (req.getBannerImageUrl() != null && !req.getBannerImageUrl().isBlank()) {
            banner.setBannerImageUrl(req.getBannerImageUrl().trim());
        } else if (banner.getBannerImageUrl() == null) {
            banner.setBannerImageUrl(film.getBackdropUrl() != null ? film.getBackdropUrl() : "/seed-media/saigon-noir.jpg");
        }

        HomepageBanner saved = homepageBannerRepository.save(banner);
        evictCatalogCaches();
        auditLogService.record(staffId, id == null ? "CREATE_BANNER" : "UPDATE_BANNER", "HOMEPAGE_BANNER",
                saved.getId(), "Cấu hình banner trang chủ cho " + film.getViTitle());

        return CatalogResponses.BannerResponse.builder()
                .id(saved.getId())
                .filmId(film.getId())
                .filmSlug(film.getSlug())
                .filmViTitle(film.getViTitle())
                .tagline(saved.getTagline())
                .bannerImageUrl(saved.getBannerImageUrl())
                .displayOrder(saved.getDisplayOrder())
                .startAt(saved.getStartAt())
                .endAt(saved.getEndAt())
                .isActive(saved.getIsActive())
                .build();
    }

    @Override
    @Transactional
    public void deleteBanner(UUID id, UUID staffId) {
        HomepageBanner b = homepageBannerRepository.findById(id)
                .orElseThrow(() -> new AppException(ErrorCode.BANNER_NOT_FOUND));
        homepageBannerRepository.delete(b);
        evictCatalogCaches();
        auditLogService.record(staffId, "DELETE_BANNER", "HOMEPAGE_BANNER", id,
                "Xóa banner trang chủ của " + b.getFilm().getViTitle());
    }

    @Override
    @Transactional(readOnly = true)
    public CursorPageResponse<CatalogResponses.PersonResponse> listPeople(
            String keyword, String cursor, Integer size, CursorDirection direction) {
        int pageSize = cursorCodec.resolvePageSize(size, CursorCodec.FALLBACK_ADMIN_PAGE_SIZE);
        CursorDirection dir = cursorCodec.resolveDirection(direction);
        CursorPayload payload = cursorCodec.decode(cursor, PERSON_SORT_KEY);
        LocalDateTime cursorAt = payload != null ? cursorCodec.asDateTime(payload) : null;
        UUID cursorId = payload != null ? payload.id() : null;
        String kw = keyword != null ? keyword.trim() : "";

        List<Person> fetched = (dir == CursorDirection.PREV && payload != null)
                ? personRepository.findKeysetPrev(kw, cursorAt, cursorId, Limit.of(pageSize + 1))
                : personRepository.findKeysetNext(kw, cursorAt, cursorId, Limit.of(pageSize + 1));

        return cursorCodec.buildPage(
                fetched, pageSize, payload != null, dir, PERSON_SORT_KEY,
                Person::getCreatedAt, Person::getId,
                p -> {
                    CatalogResponses.PersonResponse dto = domainMapper.toPersonResponse(p);
                    dto.setFilmCount(filmCreditRepository.countByPersonId(p.getId()));
                    return dto;
                }
        );
    }

    @Override
    @Transactional
    public CatalogResponses.PersonResponse savePerson(UUID id, DomainRequests.PersonRequest req, MultipartFile portraitFile, UUID staffId) {
        Person person = id == null
                ? new Person()
                : personRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.PERSON_NOT_FOUND));

        person.setFullName(req.getFullName().trim());
        person.setOriginalName(req.getOriginalName() != null ? req.getOriginalName().trim() : null);
        person.setRoleType(req.getRoleType());
        person.setNationality(req.getNationality());
        person.setBirthDate(req.getBirthDate());
        person.setBiography(req.getBiography());

        if (portraitFile != null && !portraitFile.isEmpty()) {
            person.setPortraitUrl(objectStorageClient.uploadFile("media/portraits", portraitFile));
        } else if (req.getPortraitUrl() != null) {
            person.setPortraitUrl(req.getPortraitUrl());
        }

        Person saved = personRepository.save(person);
        searchSyncService.syncPersonDocument(saved);
        auditLogService.record(staffId, id == null ? "CREATE_PERSON" : "UPDATE_PERSON", "PERSON",
                saved.getId(), saved.getFullName());

        CatalogResponses.PersonResponse dto = domainMapper.toPersonResponse(saved);
        dto.setFilmCount(filmCreditRepository.countByPersonId(saved.getId()));
        return dto;
    }

    @Override
    @Transactional
    public void deletePerson(UUID id, UUID staffId) {
        Person p = personRepository.findById(id).orElseThrow(() -> new AppException(ErrorCode.PERSON_NOT_FOUND));
        filmCreditRepository.deleteByPersonId(id);
        personRepository.delete(p);
        searchSyncService.removePersonDocument(id);
        auditLogService.record(staffId, "DELETE_PERSON", "PERSON", id, "Xóa hồ sơ nghệ sĩ " + p.getFullName());
    }

    @Override
    @Transactional
    public void linkFilmCredits(UUID personId, List<DomainRequests.CreditRequest> credits, UUID staffId) {
        Person person = personRepository.findById(personId)
                .orElseThrow(() -> new AppException(ErrorCode.PERSON_NOT_FOUND));
        filmCreditRepository.deleteByPersonId(personId);
        if (credits != null) {
            int order = 1;
            for (DomainRequests.CreditRequest cr : credits) {
                Film film = filmRepository.findByIdAndIsDeletedFalse(cr.getFilmId())
                        .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
                FilmCredit credit = FilmCredit.builder()
                        .id(new FilmCreditId(film.getId(), person.getId(), cr.getRole()))
                        .film(film)
                        .person(person)
                        .characterName(cr.getCharacterName())
                        .billingOrder(cr.getBillingOrder() != null ? cr.getBillingOrder() : order++)
                        .build();
                filmCreditRepository.save(credit);
            }
        }
        searchSyncService.syncPersonDocument(person);
        auditLogService.record(staffId, "UPDATE_FILM_CREDITS", "PERSON", personId,
                "Cập nhật danh sách phim tham gia cho " + person.getFullName());
    }

    private String normalizeType(String type) {
        String t = type.trim().toLowerCase(Locale.ROOT);
        if (t.equals("genre")) return "genres";
        if (t.equals("country")) return "countries";
        if (t.equals("topic")) return "topics";
        return t;
    }

    private void evictCatalogCaches() {
        redisCacheClient.evictByPrefix("cache:homepage:");
        redisCacheClient.evictByPrefix("cache:taxonomies:");
    }
}
