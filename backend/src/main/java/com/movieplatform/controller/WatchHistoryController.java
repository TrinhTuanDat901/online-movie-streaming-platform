package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.ProfileService;
import com.movieplatform.service.WatchHistoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/watch-history")
@RequiredArgsConstructor
public class WatchHistoryController {

    private final WatchHistoryService watchHistoryService;
    private final ProfileService profileService;

    @GetMapping
    public ApiResponse<CursorPageResponse<EngagementResponses.WatchHistoryResponse>> getContinueWatching(
            @AuthenticationPrincipal Jwt jwt,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok(watchHistoryService.getContinueWatching(user.getId(), cursor, size, direction));
    }

    @PutMapping
    public ApiResponse<EngagementResponses.WatchHistoryResponse> upsertProgress(
            @Valid @RequestBody DomainRequests.WatchProgressRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok(watchHistoryService.upsertProgress(user.getId(), req));
    }

    @DeleteMapping("/{filmId}")
    public ApiResponse<Void> removeEntry(@PathVariable UUID filmId, @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        watchHistoryService.removeEntry(user.getId(), filmId);
        return ApiResponse.okMessage("Đã xóa khỏi lịch sử xem tiếp");
    }
}
