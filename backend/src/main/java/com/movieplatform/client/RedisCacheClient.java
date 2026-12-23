package com.movieplatform.client;

import java.util.Optional;
import java.util.UUID;

public interface RedisCacheClient {
    <T> Optional<T> get(String key, Class<T> type);
    void set(String key, Object value, long ttlSeconds);
    void evictByPrefix(String prefix);

    void markLocked(String keycloakId, long ttlSeconds);
    boolean isLocked(String keycloakId);
    void clearLocked(String keycloakId);

    long incrementRateCounter(String key, long windowSeconds);
    boolean isCommentRateLimited(UUID userId, int limit, long windowSeconds);
    long incrementCommentCounter(UUID userId, long windowSeconds);
}
