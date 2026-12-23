package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.FavoriteService;
import com.movieplatform.service.ProfileService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<CursorPageResponse<CatalogResponses.FilmSummaryResponse>> getMyFavorites(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok(favoriteService.getMyFavorites(user.getId(), cursor, size, direction));
    }

    @GetMapping("/{filmId}/check")
    public ApiResponse<Map<String, Boolean>> checkFavorite(
            @PathVariable UUID filmId,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok(Map.of("favorited", favoriteService.isFavorited(user.getId(), filmId)));
    }

    @PostMapping("/{filmId}")
    public ApiResponse<Void> addFavorite(@PathVariable UUID filmId, @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        favoriteService.addFavorite(user.getId(), filmId);
        return ApiResponse.okMessage("Đã thêm phim vào danh sách yêu thích");
    }

    @DeleteMapping("/{filmId}")
    public ApiResponse<Void> removeFavorite(@PathVariable UUID filmId, @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        favoriteService.removeFavorite(user.getId(), filmId);
        return ApiResponse.okMessage("Đã xóa phim khỏi danh sách yêu thích");
    }
}
