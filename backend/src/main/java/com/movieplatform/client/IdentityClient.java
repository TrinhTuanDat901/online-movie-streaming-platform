package com.movieplatform.client;

import com.movieplatform.dto.keycloak.KeycloakDtos;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@FeignClient(name = "keycloak-identity-client", url = "${idp.url}")
public interface IdentityClient {

    @PostMapping(value = "/realms/${idp.realm}/protocol/openid-connect/token",
            consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    KeycloakDtos.TokenExchangeResponse exchangeToken(@RequestBody Map<String, ?> formParams);

    @PostMapping(value = "/admin/realms/${idp.realm}/users",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    ResponseEntity<Void> createUser(
            @RequestHeader("Authorization") String bearerToken,
            @RequestBody KeycloakDtos.UserCreationParam param);

    @PutMapping(value = "/admin/realms/${idp.realm}/users/{userId}",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    void updateUser(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId,
            @RequestBody KeycloakDtos.UserUpdateParam param);

    @PostMapping(value = "/admin/realms/${idp.realm}/users/{userId}/logout")
    void logoutUser(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId);

    @DeleteMapping(value = "/admin/realms/${idp.realm}/users/{userId}")
    void deleteUser(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId);

    @PutMapping(value = "/admin/realms/${idp.realm}/users/{userId}/execute-actions-email",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    void executeActionsEmail(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId,
            @RequestBody List<String> actions);

    @PutMapping(value = "/admin/realms/${idp.realm}/users/{userId}/reset-password",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    void resetPassword(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId,
            @RequestBody KeycloakDtos.CredentialParam credential);

    @GetMapping(value = "/admin/realms/${idp.realm}/roles/{roleName}")
    KeycloakDtos.RoleRepresentation getRealmRole(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("roleName") String roleName);

    @PostMapping(value = "/admin/realms/${idp.realm}/users/{userId}/role-mappings/realm",
            consumes = MediaType.APPLICATION_JSON_VALUE)
    void assignRealmRoles(
            @RequestHeader("Authorization") String bearerToken,
            @PathVariable("userId") String userId,
            @RequestBody List<KeycloakDtos.RoleRepresentation> roles);
}
