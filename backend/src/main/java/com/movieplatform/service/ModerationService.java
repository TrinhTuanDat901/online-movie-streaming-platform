package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.dto.response.OperationsResponses;
import com.movieplatform.enums.CommentStatus;
import com.movieplatform.enums.CursorDirection;

import java.util.UUID;

public interface ModerationService {
    CursorPageResponse<OperationsResponses.CommentModerationResponse> listModerationQueue(
            CommentStatus status, String keyword, String cursor, Integer size, CursorDirection direction);
    EngagementResponses.CommentResponse moderateComment(UUID commentId, DomainRequests.ModerationActionRequest req, UUID staffId);
    void muteOrUnmuteCustomer(UUID userId, DomainRequests.MuteCustomerRequest req, UUID staffId);
}
