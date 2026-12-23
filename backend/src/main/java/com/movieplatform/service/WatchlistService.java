package com.movieplatform.service;

import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;

import java.util.List;
import java.util.UUID;

public interface WatchlistService {
    List<EngagementResponses.WatchlistResponse> getMyWatchlists(UUID userId);
    EngagementResponses.WatchlistResponse createWatchlist(UUID userId, DomainRequests.WatchlistRequest req);
    EngagementResponses.WatchlistResponse renameWatchlist(UUID userId, UUID watchlistId, DomainRequests.WatchlistRequest req);
    void deleteWatchlist(UUID userId, UUID watchlistId);
    boolean toggleFilmInWatchlist(UUID userId, UUID watchlistId, UUID filmId);
}
