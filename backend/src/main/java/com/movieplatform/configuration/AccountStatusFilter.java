package com.movieplatform.configuration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.common.ApiResponse;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.UserRepository;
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
public class AccountStatusFilter extends OncePerRequestFilter {
    private final RedisCacheClient redisCacheClient;
    private final UserRepository userRepository;
    private final ObjectMapper objectMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth instanceof JwtAuthenticationToken jwtAuth) {
            String keycloakId = jwtAuth.getToken().getSubject();
            if (keycloakId != null && !keycloakId.isBlank()) {
                boolean locked = redisCacheClient.isLocked(keycloakId);
                if (!locked) {
                    locked = userRepository.findByKeycloakId(keycloakId)
                            .map(u -> u.getAccountStatus() == AccountStatus.LOCKED)
                            .orElse(false);
                    if (locked) {
                        redisCacheClient.markLocked(keycloakId, 3600);
                    }
                }
                if (locked) {
                    ErrorCode code = ErrorCode.ACCOUNT_LOCKED;
                    response.setStatus(code.getStatusCode().value());
                    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                    response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    response.getWriter().write(objectMapper.writeValueAsString(
                            ApiResponse.error(code.getCode(), code.getMessage())));
                    return;
                }
            }
        }
        filterChain.doFilter(request, response);
    }
}
