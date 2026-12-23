package com.movieplatform.service;

import com.movieplatform.dto.common.CursorPageResponse;
import com.movieplatform.dto.request.AuthRequests;
import com.movieplatform.dto.response.AuthResponses;
import com.movieplatform.entity.User;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.CursorDirection;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

public interface ProfileService {
    User resolveOrProvisionUser(Jwt jwt);
    AuthResponses.UserProfileResponse getOrProvisionProfile(Jwt jwt);
    AuthResponses.UserProfileResponse updateProfile(Jwt jwt, AuthRequests.UpdateProfileRequest req);
    String uploadAvatar(Jwt jwt, MultipartFile file);
    CursorPageResponse<AuthResponses.UserProfileResponse> searchCustomers(
            String keyword, AccountStatus status, String cursor, Integer size, CursorDirection direction);
    AuthResponses.CustomerDetailResponse getCustomerDetail(UUID customerId);
    AuthResponses.UserProfileResponse updateCustomerByStaff(UUID customerId, AuthRequests.UpdateProfileRequest req, UUID staffId);
}
