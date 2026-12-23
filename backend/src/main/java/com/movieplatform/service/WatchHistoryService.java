package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.enums.CursorDirection;

import java.util.UUID;

public interface WatchHistoryService {
    EngagementResponses.WatchHistoryResponse upsertProgress(UUID userId, DomainRequests.WatchProgressRequest req);
    CursorPageResponse<EngagementResponses.WatchHistoryResponse> getContinueWatching(
            UUID userId, String cursor, Integer size, CursorDirection direction);
    void removeEntry(UUID userId, UUID filmId);
}
