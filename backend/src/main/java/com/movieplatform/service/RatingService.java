package com.movieplatform.service;

import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface RatingService {
    EngagementResponses.RatingResponse submitRating(UUID userId, UUID filmId, DomainRequests.RatingRequest req);
    List<EngagementResponses.RatingResponse> getRatingsForFilm(UUID filmId);
    BigDecimal recalculateAverageRating(UUID filmId);
    void deleteUserRating(UUID userId, UUID filmId);
}
