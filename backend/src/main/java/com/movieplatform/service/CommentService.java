package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.enums.CursorDirection;

import java.util.UUID;

public interface CommentService {
    CursorPageResponse<EngagementResponses.CommentResponse> listComments(
            UUID filmId, String cursor, Integer size, CursorDirection direction);
    EngagementResponses.CommentResponse postComment(UUID userId, UUID filmId, DomainRequests.CommentRequest req);
    EngagementResponses.CommentResponse replyComment(UUID userId, UUID filmId, UUID parentId, DomainRequests.CommentRequest req);
    void flagComment(UUID commentId);
}
