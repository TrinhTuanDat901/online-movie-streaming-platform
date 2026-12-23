package com.movieplatform.service;

import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.request.RegisterRequest;
import com.movieplatform.dto.response.AuthResponses;

import java.util.UUID;

public interface KeycloakIdentityService {
    AuthResponses.UserProfileResponse registerCustomer(RegisterRequest req);
    AuthResponses.AuthTokenResponse loginLocal(AuthRequests.LoginRequest req);
    AuthResponses.AuthTokenResponse loginWithGoogleLocal(String email, String firstName, String lastName);
    void changePassword(String keycloakId, AuthRequests.ChangePasswordRequest req);
    void requestForgotPassword(String email);
    AuthResponses.UserProfileResponse createCustomerByStaff(AuthRequests.CreateCustomerRequest req, UUID staffId);
    void lockCustomer(UUID customerId, String reason, UUID staffId);
    void unlockCustomer(UUID customerId, String reason, UUID staffId);
    void resetCustomerPassword(UUID customerId, UUID staffId);
}
