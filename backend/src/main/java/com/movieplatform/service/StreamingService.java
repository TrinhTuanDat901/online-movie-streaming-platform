package com.movieplatform.service;

import com.movieplatform.dto.response.CatalogResponses;

import java.util.UUID;

public interface StreamingService {
    CatalogResponses.PlaybackResponse getActivePlaybackOptions(UUID filmId, UUID episodeId);
}
