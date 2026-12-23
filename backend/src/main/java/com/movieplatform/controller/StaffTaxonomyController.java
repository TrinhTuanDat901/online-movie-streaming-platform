package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.User;
import com.movieplatform.service.ProfileService;
import com.movieplatform.service.TaxonomyMerchandisingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff")
@RequiredArgsConstructor
public class StaffTaxonomyController {

    private final TaxonomyMerchandisingService taxonomyService;
    private final ProfileService profileService;

    @GetMapping("/taxonomies/{type}")
    public ApiResponse<List<CatalogResponses.TaxonomyResponse>> listTaxonomies(@PathVariable String type) {
        return ApiResponse.ok(taxonomyService.listTaxonomies(type));
    }

    @PostMapping("/taxonomies/{type}")
    public ApiResponse<CatalogResponses.TaxonomyResponse> createTaxonomy(
            @PathVariable String type,
            @Valid @RequestBody DomainRequests.TaxonomyRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Thêm danh mục thành công", taxonomyService.saveTaxonomy(type, null, req, staff.getId()));
    }

    @PutMapping("/taxonomies/{type}/{id}")
    public ApiResponse<CatalogResponses.TaxonomyResponse> updateTaxonomy(
            @PathVariable String type,
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.TaxonomyRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật danh mục thành công", taxonomyService.saveTaxonomy(type, id, req, staff.getId()));
    }

    @DeleteMapping("/taxonomies/{type}/{id}")
    public ApiResponse<Void> deleteTaxonomy(
            @PathVariable String type,
            @PathVariable UUID id,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        taxonomyService.deleteTaxonomy(type, id, staff.getId());
        return ApiResponse.okMessage("Đã xóa danh mục");
    }

    @GetMapping("/banners")
    public ApiResponse<List<CatalogResponses.BannerResponse>> listBanners() {
        return ApiResponse.ok(taxonomyService.listAllBanners());
    }

    @PostMapping(value = "/banners", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.BannerResponse> createBannerJson(
            @Valid @RequestBody DomainRequests.BannerRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo banner trang chủ thành công", taxonomyService.saveBanner(null, req, null, staff.getId()));
    }

    @PostMapping(value = "/banners", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.BannerResponse> createBannerMultipart(
            @Valid @RequestPart("data") DomainRequests.BannerRequest req,
            @RequestPart(value = "bannerFile", required = false) MultipartFile bannerFile,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo banner trang chủ thành công", taxonomyService.saveBanner(null, req, bannerFile, staff.getId()));
    }

    @PutMapping(value = "/banners/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.BannerResponse> updateBannerJson(
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.BannerRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật banner thành công", taxonomyService.saveBanner(id, req, null, staff.getId()));
    }

    @PutMapping(value = "/banners/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.BannerResponse> updateBannerMultipart(
            @PathVariable UUID id,
            @Valid @RequestPart("data") DomainRequests.BannerRequest req,
            @RequestPart(value = "bannerFile", required = false) MultipartFile bannerFile,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật banner thành công", taxonomyService.saveBanner(id, req, bannerFile, staff.getId()));
    }

    @DeleteMapping("/banners/{id}")
    public ApiResponse<Void> deleteBanner(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        taxonomyService.deleteBanner(id, staff.getId());
        return ApiResponse.okMessage("Đã xóa banner trang chủ");
    }
}
