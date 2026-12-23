package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.enums.CursorDirection;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface TaxonomyMerchandisingService {
    List<CatalogResponses.TaxonomyResponse> listTaxonomies(String type);
    CatalogResponses.TaxonomyResponse saveTaxonomy(String type, UUID id, DomainRequests.TaxonomyRequest req, UUID staffId);
    void deleteTaxonomy(String type, UUID id, UUID staffId);

    List<CatalogResponses.BannerResponse> listAllBanners();
    CatalogResponses.BannerResponse saveBanner(UUID id, DomainRequests.BannerRequest req, MultipartFile bannerFile, UUID staffId);
    void deleteBanner(UUID id, UUID staffId);

    CursorPageResponse<CatalogResponses.PersonResponse> listPeople(String keyword, String cursor, Integer size, CursorDirection direction);
    CatalogResponses.PersonResponse savePerson(UUID id, DomainRequests.PersonRequest req, MultipartFile portraitFile, UUID staffId);
    void deletePerson(UUID id, UUID staffId);
    void linkFilmCredits(UUID personId, List<DomainRequests.CreditRequest> credits, UUID staffId);
}
