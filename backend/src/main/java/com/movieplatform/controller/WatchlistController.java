package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.User;
import com.movieplatform.service.ProfileService;
import com.movieplatform.service.WatchlistService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/watchlists")
@RequiredArgsConstructor
public class WatchlistController {

    private final WatchlistService watchlistService;
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<List<EngagementResponses.WatchlistResponse>> getMyWatchlists(@AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok(watchlistService.getMyWatchlists(user.getId()));
    }

    @PostMapping
    public ApiResponse<EngagementResponses.WatchlistResponse> createWatchlist(
            @Valid @RequestBody DomainRequests.WatchlistRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Tạo danh sách mới thành công", watchlistService.createWatchlist(user.getId(), req));
    }

    @PutMapping("/{id}")
    public ApiResponse<EngagementResponses.WatchlistResponse> renameWatchlist(
            @PathVariable UUID id,
            @Valid @RequestBody DomainRequests.WatchlistRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Đổi tên danh sách thành công", watchlistService.renameWatchlist(user.getId(), id, req));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> deleteWatchlist(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        watchlistService.deleteWatchlist(user.getId(), id);
        return ApiResponse.okMessage("Đã xóa danh sách phát");
    }

    @PostMapping("/{id}/films/{filmId}")
    public ApiResponse<Map<String, Boolean>> toggleFilm(
            @PathVariable UUID id,
            @PathVariable UUID filmId,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        boolean added = watchlistService.toggleFilmInWatchlist(user.getId(), id, filmId);
        return ApiResponse.ok(added ? "Đã thêm phim vào danh sách" : "Đã xóa phim khỏi danh sách",
                Map.of("added", added));
    }
}
