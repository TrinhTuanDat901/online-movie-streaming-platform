package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CommentStatus;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.ModerationService;
import com.movieplatform.service.ProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/staff/moderation")
@RequiredArgsConstructor
public class StaffModerationController {

    private final ModerationService moderationService;
    private final ProfileService profileService;

    @GetMapping("/comments")
    public ApiResponse<CursorPageResponse<OperationsResponses.CommentModerationResponse>> listComments(
            @RequestParam(required = false) CommentStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(moderationService.listModerationQueue(status, keyword, cursor, size, direction));
    }

    @PatchMapping("/comments/{commentId}")
    public ApiResponse<EngagementResponses.CommentResponse> moderateComment(
            @PathVariable UUID commentId,
            @Valid @RequestBody DomainRequests.ModerationActionRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Đã thực hiện kiểm duyệt bình luận",
                moderationService.moderateComment(commentId, req, staff.getId()));
    }

    @PatchMapping("/customers/{userId}/mute")
    public ApiResponse<Void> muteCustomer(
            @PathVariable UUID userId,
            @Valid @RequestBody DomainRequests.MuteCustomerRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User staff = profileService.resolveOrProvisionUser(jwt);
        moderationService.muteOrUnmuteCustomer(userId, req, staff.getId());
        return ApiResponse.okMessage(Boolean.TRUE.equals(req.getUnmute())
                ? "Đã gỡ lệnh cấm bình luận cho khách hàng"
                : "Đã áp dụng hạn chế bình luận cho khách hàng");
    }
}
