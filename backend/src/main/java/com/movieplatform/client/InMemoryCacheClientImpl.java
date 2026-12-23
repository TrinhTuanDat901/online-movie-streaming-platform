package com.movieplatform.client;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
@ConditionalOnProperty(name = "app.cache.mode", havingValue = "memory", matchIfMissing = true)
public class InMemoryCacheClientImpl implements RedisCacheClient {

    private record CacheEntry(Object value, Instant expiresAt) {}
    private record CounterEntry(AtomicLong count, Instant expiresAt) {}

    private final ConcurrentHashMap<String, CacheEntry> cache = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Instant> lockedUsers = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, CounterEntry> rateCounters = new ConcurrentHashMap<>();

    @Override
    @SuppressWarnings("unchecked")
    public <T> Optional<T> get(String key, Class<T> type) {
        CacheEntry entry = cache.get(key);
        if (entry == null || Instant.now().isAfter(entry.expiresAt)) {
            cache.remove(key);
            return Optional.empty();
        }
        if (type.isInstance(entry.value)) {
            return Optional.of((T) entry.value);
        }
        return Optional.empty();
    }

    @Override
    public void set(String key, Object value, long ttlSeconds) {
        if (value == null) return;
        cache.put(key, new CacheEntry(value, Instant.now().plusSeconds(ttlSeconds)));
    }

    @Override
    public void evictByPrefix(String prefix) {
        cache.keySet().removeIf(k -> k.startsWith(prefix));
    }

    @Override
    public void markLocked(String keycloakId, long ttlSeconds) {
        lockedUsers.put("auth:locked:" + keycloakId, Instant.now().plusSeconds(ttlSeconds));
    }

    @Override
    public boolean isLocked(String keycloakId) {
        String key = "auth:locked:" + keycloakId;
        Instant exp = lockedUsers.get(key);
        if (exp == null) return false;
        if (Instant.now().isAfter(exp)) {
            lockedUsers.remove(key);
            return false;
        }
        return true;
    }

    @Override
    public void clearLocked(String keycloakId) {
        lockedUsers.remove("auth:locked:" + keycloakId);
    }

    @Override
    public long incrementRateCounter(String key, long windowSeconds) {
        Instant now = Instant.now();
        CounterEntry entry = rateCounters.compute(key, (k, existing) -> {
            if (existing == null || now.isAfter(existing.expiresAt)) {
                return new CounterEntry(new AtomicLong(1), now.plusSeconds(windowSeconds));
            }
            existing.count.incrementAndGet();
            return existing;
        });
        return entry.count.get();
    }

    @Override
    public boolean isCommentRateLimited(UUID userId, int limit, long windowSeconds) {
        String key = "rate_limit:comment:" + userId;
        CounterEntry entry = rateCounters.get(key);
        if (entry == null || Instant.now().isAfter(entry.expiresAt)) {
            return false;
        }
        return entry.count.get() >= limit;
    }

    @Override
    public long incrementCommentCounter(UUID userId, long windowSeconds) {
        return incrementRateCounter("rate_limit:comment:" + userId, windowSeconds);
    }
}
