package com.movieplatform.controller;

import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.service.CommentService;
import com.movieplatform.service.ProfileService;
import com.movieplatform.service.RatingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class CommentRatingController {

    private final CommentService commentService;
    private final RatingService ratingService;
    private final ProfileService profileService;

    @GetMapping("/films/{filmId}/comments")
    public ApiResponse<CursorPageResponse<EngagementResponses.CommentResponse>> listComments(
            @PathVariable UUID filmId,
            @RequestParam(required = false) String cursor,
            @RequestParam(required = false) Integer size,
            @RequestParam(defaultValue = "NEXT") CursorDirection direction) {
        return ApiResponse.ok(commentService.listComments(filmId, cursor, size, direction));
    }

    @PostMapping("/films/{filmId}/comments")
    public ApiResponse<EngagementResponses.CommentResponse> postComment(
            @PathVariable UUID filmId,
            @Valid @RequestBody DomainRequests.CommentRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Đăng bình luận thành công", commentService.postComment(user.getId(), filmId, req));
    }

    @PostMapping("/films/{filmId}/comments/{parentId}/replies")
    public ApiResponse<EngagementResponses.CommentResponse> replyComment(
            @PathVariable UUID filmId,
            @PathVariable UUID parentId,
            @Valid @RequestBody DomainRequests.CommentRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Phản hồi bình luận thành công",
                commentService.replyComment(user.getId(), filmId, parentId, req));
    }

    @PostMapping("/comments/{commentId}/flag")
    public ApiResponse<Void> flagComment(@PathVariable UUID commentId) {
        commentService.flagComment(commentId);
        return ApiResponse.okMessage("Đã báo cáo bình luận cho quản trị viên xem xét");
    }

    @GetMapping("/films/{filmId}/ratings")
    public ApiResponse<List<EngagementResponses.RatingResponse>> listRatings(@PathVariable UUID filmId) {
        return ApiResponse.ok(ratingService.getRatingsForFilm(filmId));
    }

    @PostMapping("/films/{filmId}/ratings")
    public ApiResponse<EngagementResponses.RatingResponse> submitRating(
            @PathVariable UUID filmId,
            @Valid @RequestBody DomainRequests.RatingRequest req,
            @AuthenticationPrincipal Jwt jwt) {
        User user = profileService.resolveOrProvisionUser(jwt);
        return ApiResponse.ok("Cảm ơn bạn đã đánh giá bộ phim!", ratingService.submitRating(user.getId(), filmId, req));
    }
}
