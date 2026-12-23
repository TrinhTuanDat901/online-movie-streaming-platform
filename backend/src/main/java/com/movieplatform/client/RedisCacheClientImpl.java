package com.movieplatform.client;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.cache.mode", havingValue = "redis")
public class RedisCacheClientImpl implements RedisCacheClient {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public <T> Optional<T> get(String key, Class<T> type) {
        try {
            String raw = redisTemplate.opsForValue().get(key);
            if (raw == null) return Optional.empty();
            return Optional.of(objectMapper.readValue(raw, type));
        } catch (Exception e) {
            log.warn("Redis get failed for {}: {}", key, e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void set(String key, Object value, long ttlSeconds) {
        try {
            String json = objectMapper.writeValueAsString(value);
            redisTemplate.opsForValue().set(key, json, Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("Redis set failed for {}: {}", key, e.getMessage());
        }
    }

    @Override
    public void evictByPrefix(String prefix) {
        try {
            Set<String> keys = redisTemplate.keys(prefix + "*");
            if (keys != null && !keys.isEmpty()) {
                redisTemplate.delete(keys);
            }
        } catch (Exception e) {
            log.warn("Redis evict failed for {}: {}", prefix, e.getMessage());
        }
    }

    @Override
    public void markLocked(String keycloakId, long ttlSeconds) {
        try {
            redisTemplate.opsForValue().set("auth:locked:" + keycloakId, "1", Duration.ofSeconds(ttlSeconds));
        } catch (Exception e) {
            log.warn("Redis markLocked failed: {}", e.getMessage());
        }
    }

    @Override
    public boolean isLocked(String keycloakId) {
        try {
            return Boolean.TRUE.equals(redisTemplate.hasKey("auth:locked:" + keycloakId));
        } catch (Exception e) {
            log.warn("Redis isLocked failed: {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void clearLocked(String keycloakId) {
        try {
            redisTemplate.delete("auth:locked:" + keycloakId);
        } catch (Exception e) {
            log.warn("Redis clearLocked failed: {}", e.getMessage());
        }
    }

    @Override
    public long incrementRateCounter(String key, long windowSeconds) {
        try {
            Long val = redisTemplate.opsForValue().increment(key);
            if (val != null && val == 1L) {
                redisTemplate.expire(key, Duration.ofSeconds(windowSeconds));
            }
            return val != null ? val : 1L;
        } catch (Exception e) {
            log.warn("Redis rate increment failed: {}", e.getMessage());
            return 1L;
        }
    }

    @Override
    public boolean isCommentRateLimited(UUID userId, int limit, long windowSeconds) {
        try {
            String raw = redisTemplate.opsForValue().get("rate_limit:comment:" + userId);
            return raw != null && Long.parseLong(raw) >= limit;
        } catch (Exception e) {
            return false;
        }
    }

    @Override
    public long incrementCommentCounter(UUID userId, long windowSeconds) {
        return incrementRateCounter("rate_limit:comment:" + userId, windowSeconds);
    }
}
