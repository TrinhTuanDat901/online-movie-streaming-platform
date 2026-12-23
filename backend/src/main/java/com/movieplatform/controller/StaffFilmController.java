package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.enums.FilmFormat;
import com.movieplatform.enums.Visibility;
import com.movieplatform.service.ProfileService;
import com.movieplatform.service.StaffFilmService;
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
public class StaffFilmController {

    private final StaffFilmService staffFilmService;
    private final ProfileService profileService;

    @GetMapping("/films")
    public ApiResponse<CursorPageResponse<CatalogResponses.FilmSummaryResponse>> listFilms(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) FilmFormat format,
            @RequestParam(required = false) Visibility visibility,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(staffFilmService.listAllFilms(keyword, format, visibility, cursor, size, direction));
    }

    @GetMapping("/films/{id}")
    public ApiResponse<CatalogResponses.FilmDetailResponse> getFilm(@PathVariable UUID id) {
        return ApiResponse.ok(staffFilmService.getFilmById(id));
    }

    @PostMapping(value = "/films", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.FilmDetailResponse> createFilmJson(
            @Valid @RequestBody DomainRequests.FilmUpsertRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo phim mới thành công",
                staffFilmService.createOrUpdateFilm(null, req, null, null, staff.getId()));
    }

    @PostMapping(value = "/films", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.FilmDetailResponse> createFilmMultipart(
            @Valid @RequestPart("data") DomainRequests.FilmUpsertRequest req,
            @RequestPart(value = "poster", required = false) MultipartFile poster,
            @RequestPart(value = "backdrop", required = false) MultipartFile backdrop,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo phim mới thành công",
                staffFilmService.createOrUpdateFilm(null, req, poster, backdrop, staff.getId()));
    }

    @PutMapping(value = "/films/{id}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ApiResponse<CatalogResponses.FilmDetailResponse> updateFilmJson(
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.FilmUpsertRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật phim thành công",
                staffFilmService.createOrUpdateFilm(id, req, null, null, staff.getId()));
    }

    @PutMapping(value = "/films/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.FilmDetailResponse> updateFilmMultipart(
            @PathVariable UUID id,
            @Valid @RequestPart("data") DomainRequests.FilmUpsertRequest req,
            @RequestPart(value = "poster", required = false) MultipartFile poster,
            @RequestPart(value = "backdrop", required = false) MultipartFile backdrop,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật phim thành công",
                staffFilmService.createOrUpdateFilm(id, req, poster, backdrop, staff.getId()));
    }

    @PatchMapping("/films/{id}/publish")
    public ApiResponse<Void> publishFilm(
            @PathVariable UUID id,
            @RequestParam(required = false) Visibility visibility,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.publishFilm(id, visibility, staff.getId());
        return ApiResponse.okMessage("Cập nhật trạng thái xuất bản thành công");
    }

    @DeleteMapping("/films/{id}")
    public ApiResponse<Void> archiveFilm(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.archiveFilm(id, staff.getId());
        return ApiResponse.okMessage("Đã lưu trữ (xóa mềm) bộ phim khỏi danh mục công khai");
    }

    @GetMapping("/films/{filmId}/seasons")
    public ApiResponse<List<CatalogResponses.SeasonResponse>> listSeasons(@PathVariable UUID filmId) {
        return ApiResponse.ok(staffFilmService.getSeasonsAndEpisodes(filmId));
    }

    @PostMapping("/films/{filmId}/seasons")
    public ApiResponse<CatalogResponses.SeasonResponse> createSeason(
            @PathVariable UUID filmId,
            @Valid @RequestBody DomainRequests.SeasonRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Lưu mùa phim thành công", staffFilmService.upsertSeason(filmId, req, staff.getId()));
    }

    @PutMapping("/films/{filmId}/seasons")
    public ApiResponse<CatalogResponses.SeasonResponse> updateSeason(
            @PathVariable UUID filmId,
            @Valid @RequestBody DomainRequests.SeasonRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật mùa phim thành công", staffFilmService.upsertSeason(filmId, req, staff.getId()));
    }

    @DeleteMapping("/seasons/{seasonId}")
    public ApiResponse<Void> deleteSeason(@PathVariable UUID seasonId, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.deleteSeason(seasonId, staff.getId());
        return ApiResponse.okMessage("Đã xóa mùa phim");
    }

    @PostMapping("/seasons/{seasonId}/episodes")
    public ApiResponse<CatalogResponses.EpisodeResponse> createEpisode(
            @PathVariable UUID seasonId,
            @Valid @RequestBody DomainRequests.EpisodeRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Lưu tập phim thành công", staffFilmService.upsertEpisode(seasonId, req, staff.getId()));
    }

    @PutMapping("/seasons/{seasonId}/episodes")
    public ApiResponse<CatalogResponses.EpisodeResponse> updateEpisode(
            @PathVariable UUID seasonId,
            @Valid @RequestBody DomainRequests.EpisodeRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật tập phim thành công", staffFilmService.upsertEpisode(seasonId, req, staff.getId()));
    }

    @DeleteMapping("/episodes/{episodeId}")
    public ApiResponse<Void> deleteEpisode(@PathVariable UUID episodeId, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.deleteEpisode(episodeId, staff.getId());
        return ApiResponse.okMessage("Đã xóa tập phim");
    }

    @GetMapping("/media")
    public ApiResponse<CatalogResponses.PlaybackResponse> getMedia(
            @RequestParam UUID filmId,
            @RequestParam(required = false) UUID episodeId) {
        return ApiResponse.ok(staffFilmService.getAllMediaForStaff(filmId, episodeId));
    }

    @PostMapping("/streaming-sources")
    public ApiResponse<CatalogResponses.StreamingSourceResponse> addStreamingSource(
            @Valid @RequestBody DomainRequests.StreamingSourceRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Lưu nguồn phát thành công", staffFilmService.upsertStreamingSource(req, staff.getId()));
    }

    @PutMapping("/streaming-sources")
    public ApiResponse<CatalogResponses.StreamingSourceResponse> updateStreamingSource(
            @Valid @RequestBody DomainRequests.StreamingSourceRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cập nhật nguồn phát thành công", staffFilmService.upsertStreamingSource(req, staff.getId()));
    }

    @DeleteMapping("/streaming-sources/{id}")
    public ApiResponse<Void> deleteStreamingSource(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.deleteStreamingSource(id, staff.getId());
        return ApiResponse.okMessage("Đã xóa nguồn phát");
    }

    @PostMapping(value = "/subtitles", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ApiResponse<CatalogResponses.SubtitleResponse> uploadSubtitle(
            @RequestParam(required = false) UUID filmId,
            @RequestParam(required = false) UUID episodeId,
            @RequestParam String languageLabel,
            @RequestParam(defaultValue = "false") Boolean isDefault,
            @RequestPart("file") MultipartFile file,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tải lên phụ đề thành công",
                staffFilmService.uploadSubtitle(filmId, episodeId, languageLabel, isDefault, file, staff.getId()));
    }

    @DeleteMapping("/subtitles/{id}")
    public ApiResponse<Void> deleteSubtitle(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        staffFilmService.deleteSubtitle(id, staff.getId());
        return ApiResponse.okMessage("Đã xóa phụ đề");
    }
}
