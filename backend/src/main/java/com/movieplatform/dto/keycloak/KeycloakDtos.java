package com.movieplatform.dto.keycloak;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

import java.util.List;

public class KeycloakDtos {

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor
    public static class TokenExchangeResponse {
        @JsonProperty("access_token")
        private String accessToken;
        @JsonProperty("expires_in")
        private long expiresIn;
        @JsonProperty("token_type")
        private String tokenType;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UserCreationParam {
        private String username;
        private String email;
        private String firstName;
        private String lastName;
        private boolean enabled;
        private boolean emailVerified;
        private List<CredentialParam> credentials;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class UserUpdateParam {
        private Boolean enabled;
        private String firstName;
        private String lastName;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class CredentialParam {
        @Builder.Default
        private String type = "password";
        private String value;
        private boolean temporary;
    }

    @Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
    public static class RoleRepresentation {
        private String id;
        private String name;
    }
}
