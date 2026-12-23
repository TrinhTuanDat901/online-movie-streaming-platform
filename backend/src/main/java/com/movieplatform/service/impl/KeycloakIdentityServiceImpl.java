package com.movieplatform.service.impl;

import com.movieplatform.client.IdentityClient;
import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.configuration.KeycloakProperties;
import com.movieplatform.configuration.LocalJwtConfig;
import com.movieplatform.dto.keycloak.KeycloakDtos;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.request.RegisterRequest;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.RoleType;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.mapper.DomainMapper;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.service.AuditLogService;
import com.movieplatform.service.KeycloakIdentityService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Slf4j
@Service
@RequiredArgsConstructor
public class KeycloakIdentityServiceImpl implements KeycloakIdentityService {

    private final IdentityClient identityClient;
    private final KeycloakProperties keycloakProperties;
    private final UserRepository userRepository;
    private final RedisCacheClient redisCacheClient;
    private final AuditLogService auditLogService;
    private final DomainMapper domainMapper;

    @Autowired(required = false)
    private LocalJwtConfig localJwtConfig;

    @Value("${app.auth.mode:local}")
    private String authMode;

    /**
     * In-memory credential simulator used strictly in `local` dev profile (never persisted in PostgreSQL,
     * keeping zero password columns in the 24-table schema per BR-AA-02).
     */
    private final ConcurrentHashMap<String, String> localPasswords = new ConcurrentHashMap<>();
    private final ConcurrentHashMap<String, Integer> failedLoginAttempts = new ConcurrentHashMap<>();

    public void seedLocalCredential(String email, String password) {
        localPasswords.put(email.toLowerCase(Locale.ROOT), password);
    }

    @Override
    @Transactional
    public AuthResponses.UserProfileResponse registerCustomer(RegisterRequest req) {
        String cleanEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        if ("keycloak".equalsIgnoreCase(authMode)) {
            return registerViaKeycloak(req.getFirstName().trim(), req.getLastName().trim(), cleanEmail, req.getPassword(), null, false);
        }

        String kcId = UUID.randomUUID().toString();
        localPasswords.put(cleanEmail, req.getPassword());
        User user = User.builder()
                .keycloakId(kcId)
                .email(cleanEmail)
                .firstName(sanitizePlain(req.getFirstName()))
                .lastName(sanitizePlain(req.getLastName()))
                .role(RoleType.CUSTOMER)
                .accountStatus(AccountStatus.ACTIVE)
                .isMuted(false)
                .build();
        User saved = userRepository.save(user);
        return domainMapper.toUserProfileResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public AuthResponses.AuthTokenResponse loginLocal(AuthRequests.LoginRequest req) {
        if (!"local".equalsIgnoreCase(authMode) || localJwtConfig == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Chế độ Keycloak OIDC đang bật — vui lòng đăng nhập qua trang Keycloak");
        }
        String email = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (failedLoginAttempts.getOrDefault(email, 0) >= 5) {
            throw new AppException(ErrorCode.RATE_LIMIT_EXCEEDED, "Tài khoản tạm khóa 15 phút do nhập sai mật khẩu quá 5 lần (BR-AA-09)");
        }

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> {
                    failedLoginAttempts.merge(email, 1, Integer::sum);
                    return new AppException(ErrorCode.INVALID_CREDENTIALS);
                });

        String expectedPassword = localPasswords.get(email);
        if (expectedPassword == null || !expectedPassword.equals(req.getPassword())) {
            failedLoginAttempts.merge(email, 1, Integer::sum);
            throw new AppException(ErrorCode.INVALID_CREDENTIALS);
        }

        if (user.getAccountStatus() == AccountStatus.LOCKED || redisCacheClient.isLocked(user.getKeycloakId())) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }

        failedLoginAttempts.remove(email);
        String token = localJwtConfig.issueAccessToken(
                user.getKeycloakId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
        return AuthResponses.AuthTokenResponse.builder()
                .accessToken(token)
                .refreshToken("local-refresh-" + user.getKeycloakId())
                .expiresIn(7200)
                .user(domainMapper.toUserProfileResponse(user))
                .build();
    }

    @Override
    @Transactional
    public AuthResponses.AuthTokenResponse loginWithGoogleLocal(String email, String firstName, String lastName) {
        if (!"local".equalsIgnoreCase(authMode) || localJwtConfig == null) {
            throw new AppException(ErrorCode.UNAUTHORIZED, "Vui lòng dùng Google OAuth2 Identity Brokering trên Keycloak");
        }
        String cleanEmail = (email == null || email.isBlank()) ? "google.viewer@phimbui.vn" : email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmailIgnoreCase(cleanEmail).orElseGet(() -> {
            User created = User.builder()
                    .keycloakId("google-" + UUID.randomUUID())
                    .email(cleanEmail)
                    .firstName(firstName != null && !firstName.isBlank() ? firstName : "Minh")
                    .lastName(lastName != null && !lastName.isBlank() ? lastName : "Người Dùng Google")
                    .role(RoleType.CUSTOMER)
                    .accountStatus(AccountStatus.ACTIVE)
                    .isMuted(false)
                    .build();
            return userRepository.save(created);
        });

        if (user.getAccountStatus() == AccountStatus.LOCKED) {
            throw new AppException(ErrorCode.ACCOUNT_LOCKED);
        }

        String token = localJwtConfig.issueAccessToken(
                user.getKeycloakId(), user.getEmail(), user.getFirstName(), user.getLastName(), user.getRole().name());
        return AuthResponses.AuthTokenResponse.builder()
                .accessToken(token)
                .refreshToken("local-google-refresh-" + user.getKeycloakId())
                .expiresIn(7200)
                .user(domainMapper.toUserProfileResponse(user))
                .build();
    }

    @Override
    @Transactional
    public void changePassword(String keycloakId, AuthRequests.ChangePasswordRequest req) {
        User user = userRepository.findByKeycloakId(keycloakId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));

        if ("keycloak".equalsIgnoreCase(authMode)) {
            String adminToken = obtainAdminBearerToken();
            identityClient.resetPassword(adminToken, keycloakId, KeycloakDtos.CredentialParam.builder()
                    .value(req.getNewPassword())
                    .temporary(false)
                    .build());
            return;
        }

        String email = user.getEmail().toLowerCase(Locale.ROOT);
        String current = localPasswords.get(email);
        if (current == null) {
            throw new AppException(ErrorCode.INVALID_PASSWORD, "Tài khoản đăng nhập bằng Google chưa có mật khẩu nội bộ");
        }
        if (!current.equals(req.getCurrentPassword())) {
            throw new AppException(ErrorCode.INVALID_PASSWORD, "Mật khẩu hiện tại không chính xác");
        }
        localPasswords.put(email, req.getNewPassword());
    }

    @Override
    public void requestForgotPassword(String email) {
        String cleanEmail = email.trim().toLowerCase(Locale.ROOT);
        if ("keycloak".equalsIgnoreCase(authMode)) {
            userRepository.findByEmailIgnoreCase(cleanEmail).ifPresent(user -> {
                try {
                    identityClient.executeActionsEmail(obtainAdminBearerToken(), user.getKeycloakId(), List.of("UPDATE_PASSWORD"));
                } catch (Exception e) {
                    log.warn("Keycloak forgot-password dispatch warning: {}", e.getMessage());
                }
            });
        }
        // Always return neutrally to prevent account enumeration (Section II.2.4)
    }

    @Override
    @Transactional
    public AuthResponses.UserProfileResponse createCustomerByStaff(AuthRequests.CreateCustomerRequest req, UUID staffId) {
        String cleanEmail = req.getEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(cleanEmail)) {
            throw new AppException(ErrorCode.EMAIL_EXISTED);
        }

        AuthResponses.UserProfileResponse response;
        if ("keycloak".equalsIgnoreCase(authMode)) {
            response = registerViaKeycloak(req.getFirstName().trim(), req.getLastName().trim(), cleanEmail, req.getPassword(), req.getGender(), true);
        } else {
            localPasswords.put(cleanEmail, req.getPassword());
            User saved = userRepository.save(User.builder()
                    .keycloakId(UUID.randomUUID().toString())
                    .email(cleanEmail)
                    .firstName(sanitizePlain(req.getFirstName()))
                    .lastName(sanitizePlain(req.getLastName()))
                    .gender(req.getGender())
                    .role(RoleType.CUSTOMER)
                    .accountStatus(AccountStatus.ACTIVE)
                    .isMuted(false)
                    .build());
            response = domainMapper.toUserProfileResponse(saved);
        }

        auditLogService.record(staffId, "CREATE_CUSTOMER", "USER", response.getId(),
                "Nhân viên tạo tài khoản thành viên mới: " + cleanEmail);
        return response;
    }

    @Override
    @Transactional
    public void lockCustomer(UUID customerId, String reason, UUID staffId) {
        validateReason(reason);
        User target = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (target.getRole() == RoleType.STAFF) {
            throw new AppException(ErrorCode.CANNOT_MODIFY_STAFF);
        }

        if ("keycloak".equalsIgnoreCase(authMode)) {
            String adminToken = obtainAdminBearerToken();
            identityClient.updateUser(adminToken, target.getKeycloakId(), KeycloakDtos.UserUpdateParam.builder().enabled(false).build());
            identityClient.logoutUser(adminToken, target.getKeycloakId());
        }

        redisCacheClient.markLocked(target.getKeycloakId(), 86400);
        target.lock();
        userRepository.save(target);
        auditLogService.record(staffId, "LOCK_CUSTOMER", "USER", target.getId(), reason.trim());
    }

    @Override
    @Transactional
    public void unlockCustomer(UUID customerId, String reason, UUID staffId) {
        validateReason(reason);
        User target = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (target.getRole() == RoleType.STAFF) {
            throw new AppException(ErrorCode.CANNOT_MODIFY_STAFF);
        }

        if ("keycloak".equalsIgnoreCase(authMode)) {
            String adminToken = obtainAdminBearerToken();
            identityClient.updateUser(adminToken, target.getKeycloakId(), KeycloakDtos.UserUpdateParam.builder().enabled(true).build());
        }

        redisCacheClient.clearLocked(target.getKeycloakId());
        target.unlock();
        userRepository.save(target);
        auditLogService.record(staffId, "UNLOCK_CUSTOMER", "USER", target.getId(), reason.trim());
    }

    @Override
    @Transactional
    public void resetCustomerPassword(UUID customerId, UUID staffId) {
        User target = userRepository.findById(customerId)
                .orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        if (target.getRole() == RoleType.STAFF) {
            throw new AppException(ErrorCode.CANNOT_MODIFY_STAFF);
        }

        if ("keycloak".equalsIgnoreCase(authMode)) {
            String adminToken = obtainAdminBearerToken();
            identityClient.executeActionsEmail(adminToken, target.getKeycloakId(), List.of("UPDATE_PASSWORD"));
        } else {
            localPasswords.put(target.getEmail().toLowerCase(Locale.ROOT), "PhimBui@123");
        }

        auditLogService.record(staffId, "RESET_CUSTOMER_PASSWORD", "USER", target.getId(),
                "Kích hoạt đặt lại mật khẩu cho khách hàng " + target.getEmail());
    }

    private AuthResponses.UserProfileResponse registerViaKeycloak(
            String firstName, String lastName, String email, String password, String gender, boolean emailVerified) {
        String adminToken = obtainAdminBearerToken();
        String createdKeycloakId = null;
        try {
            KeycloakDtos.UserCreationParam param = KeycloakDtos.UserCreationParam.builder()
                    .username(email)
                    .email(email)
                    .firstName(sanitizePlain(firstName))
                    .lastName(sanitizePlain(lastName))
                    .enabled(true)
                    .emailVerified(emailVerified)
                    .credentials(List.of(KeycloakDtos.CredentialParam.builder()
                            .value(password)
                            .temporary(false)
                            .build()))
                    .build();
            ResponseEntity<Void> res = identityClient.createUser(adminToken, param);
            URI location = res.getHeaders().getLocation();
            if (location == null) {
                throw new AppException(ErrorCode.IDENTITY_PROVIDER_ERROR);
            }
            String path = location.getPath();
            createdKeycloakId = path.substring(path.lastIndexOf('/') + 1);

            KeycloakDtos.RoleRepresentation role = identityClient.getRealmRole(adminToken, RoleType.CUSTOMER.name());
            identityClient.assignRealmRoles(adminToken, createdKeycloakId, List.of(role));
            if (!emailVerified) {
                try {
                    identityClient.executeActionsEmail(adminToken, createdKeycloakId, List.of("VERIFY_EMAIL"));
                } catch (Exception ignored) {
                }
            }

            User user = User.builder()
                    .keycloakId(createdKeycloakId)
                    .email(email)
                    .firstName(sanitizePlain(firstName))
                    .lastName(sanitizePlain(lastName))
                    .gender(gender)
                    .role(RoleType.CUSTOMER)
                    .accountStatus(AccountStatus.ACTIVE)
                    .isMuted(false)
                    .build();
            return domainMapper.toUserProfileResponse(userRepository.save(user));
        } catch (Exception ex) {
            // Compensating rollback per BR-AA-06
            if (createdKeycloakId != null) {
                try {
                    identityClient.deleteUser(adminToken, createdKeycloakId);
                } catch (Exception rollbackEx) {
                    log.error("Failed compensating Keycloak delete for {}", createdKeycloakId, rollbackEx);
                }
            }
            if (ex instanceof AppException appEx) throw appEx;
            throw new AppException(ErrorCode.IDENTITY_PROVIDER_ERROR, "Không thể tạo tài khoản trên Keycloak: " + ex.getMessage());
        }
    }

    private String obtainAdminBearerToken() {
        Map<String, String> form = new HashMap<>();
        form.put("grant_type", "client_credentials");
        form.put("client_id", keycloakProperties.getClientId());
        form.put("client_secret", keycloakProperties.getClientSecret());
        KeycloakDtos.TokenExchangeResponse token = identityClient.exchangeToken(form);
        return "Bearer " + token.getAccessToken();
    }

    private void validateReason(String reason) {
        if (reason == null || reason.trim().length() < 5 || reason.trim().length() > 1000) {
            throw new AppException(ErrorCode.REASON_REQUIRED);
        }
    }

    private String sanitizePlain(String text) {
        return text == null ? "" : text.replaceAll("<[^>]*>", "").trim();
    }
}
