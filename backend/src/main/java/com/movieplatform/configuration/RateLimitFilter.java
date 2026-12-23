package com.movieplatform.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.SystemSettingRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {
    private final RedisCacheClient redisCacheClient;
    private final SystemSettingRepository systemSettingRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String uri = request.getRequestURI();
        if (!uri.startsWith("/api/v1/") || "OPTIONS".equalsIgnoreCase(request.getMethod())) {
            filterChain.doFilter(request, response);
            return;
        }

        String method = request.getMethod().toUpperCase();
        String clientIp = resolveClientIp(request);
        String subject = resolveAuthenticatedSubject();

        RatePolicy policy = resolvePolicy(uri, method, clientIp, subject);
        if (policy != null) {
            long current = redisCacheClient.incrementRateCounter(policy.key, policy.windowSec);
            long remaining = Math.max(0, policy.limit - current);
            response.setHeader("X-RateLimit-Limit", String.valueOf(policy.limit));
            response.setHeader("X-RateLimit-Remaining", String.valueOf(remaining));
            response.setHeader("X-RateLimit-Reset", String.valueOf(policy.windowSec));

            if (current > policy.limit) {
                response.setHeader("Retry-After", String.valueOf(policy.windowSec));
                ErrorCode code = ErrorCode.RATE_LIMIT_EXCEEDED;
                response.setStatus(code.getStatusCode().value());
                response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                response.getWriter().write(objectMapper.writeValueAsString(
                        ApiResponse.error(code.getCode(), code.getMessage())));
                return;
            }
        }
        filterChain.doFilter(request, response);
    }

    private RatePolicy resolvePolicy(String uri, String method, String ip, String subject) {
        if (uri.equals("/api/v1/auth/register") && method.equals("POST")) {
            return new RatePolicy("rate_limit:api:register:" + ip, getIntSetting("rate_limit_auth_register_rph", 30), 3600);
        }
        if (uri.equals("/api/v1/issue-reports") && method.equals("POST")) {
            String keyId = subject != null ? subject : ip;
            return new RatePolicy("rate_limit:api:issue:" + keyId, getIntSetting("rate_limit_issue_report_rph", 30), 3600);
        }
        if (uri.equals("/api/v1/me/avatar") && method.equals("POST")) {
            String keyId = subject != null ? subject : ip;
            return new RatePolicy("rate_limit:api:upload:" + keyId, getIntSetting("rate_limit_upload_rph", 20), 3600);
        }
        if (uri.startsWith("/api/v1/staff/")) {
            String keyId = subject != null ? subject : ip;
            return new RatePolicy("rate_limit:api:staff:" + keyId, getIntSetting("rate_limit_staff_rpm", 300), 60);
        }
        if (uri.startsWith("/api/v1/films/search") || uri.startsWith("/api/v1/films/autocomplete")) {
            return new RatePolicy("rate_limit:api:search:" + ip, getIntSetting("rate_limit_search_autocomplete_rpm", 120), 60);
        }
        if (!method.equals("GET") && (uri.startsWith("/api/v1/favorites")
                || uri.startsWith("/api/v1/watchlists")
                || uri.startsWith("/api/v1/watch-history")
                || uri.contains("/ratings"))) {
            String keyId = subject != null ? subject : ip;
            return new RatePolicy("rate_limit:api:write:" + keyId, getIntSetting("rate_limit_customer_write_rpm", 60), 60);
        }
        if (method.equals("GET") && (uri.startsWith("/api/v1/public/")
                || uri.startsWith("/api/v1/films")
                || uri.startsWith("/api/v1/taxonomies")
                || uri.startsWith("/api/v1/people"))) {
            return new RatePolicy("rate_limit:api:public:" + ip, getIntSetting("rate_limit_public_rpm", 240), 60);
        }
        return null;
    }

    private int getIntSetting(String key, int fallback) {
        return systemSettingRepository.findBySettingKey(key)
                .map(s -> {
                    try {
                        return Integer.parseInt(s.getSettingValue().trim());
                    } catch (NumberFormatException e) {
                        return fallback;
                    }
                })
                .orElse(fallback);
    }

    private String resolveClientIp(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
    }

    private String resolveAuthenticatedSubject() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            return jwtAuth.getToken().getSubject();
        }
        return null;
    }

    private record RatePolicy(String key, int limit, long windowSec) {}
}
