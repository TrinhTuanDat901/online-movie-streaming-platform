package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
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
@RequestMapping("/api/v1/staff/people")
@RequiredArgsConstructor
public class StaffPersonController {

    private final TaxonomyMerchandisingService taxonomyService;
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<CursorPageResponse<CatalogResponses.PersonResponse>> listPeople(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(taxonomyService.listPeople(keyword, cursor, size, direction));
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.PersonResponse> createPersonJson(
            @Valid @RequestBody DomainRequests.PersonRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Thêm nghệ sĩ thành công", taxonomyService.savePerson(null, req, null, staff.getId()));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.PersonResponse> createPersonMultipart(
            @Valid @RequestPart("data") DomainRequests.PersonRequest req,
            @RequestPart(value = "portrait", required = false) MultipartFile portrait,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Thêm nghệ sĩ thành công", taxonomyService.savePerson(null, req, portrait, staff.getId()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.PersonResponse> updatePersonJson(
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.PersonRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật nghệ sĩ thành công", taxonomyService.savePerson(id, req, null, staff.getId()));
    }

    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.PersonResponse> updatePersonMultipart(
            @PathVariable UUID id,
            @Valid @RequestPart("data") DomainRequests.PersonRequest req,
            @RequestPart(value = "portrait", required = false) MultipartFile portrait,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật nghệ sĩ thành công", taxonomyService.savePerson(id, req, portrait, staff.getId()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deletePerson(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        taxonomyService.deletePerson(id, staff.getId());
        return ApiResponse.okMessage("Đã xóa hồ sơ diễn viên / đạo diễn");
    }

    @PutMapping("/{personId}/credits")
    public ApiResponse<Void> linkCredits(
            @PathVariable UUID personId,
            @Valid @RequestBody List<DomainRequests.CreditRequest> credits,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        taxonomyService.linkFilmCredits(personId, credits, staff.getId());
        return ApiResponse.okMessage("Cập nhật danh sách phim tham gia thành công");
    }
}
