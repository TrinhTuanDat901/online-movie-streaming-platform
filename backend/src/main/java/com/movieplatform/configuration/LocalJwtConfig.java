package com.movieplatform.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;

/**
 * Local-mode RS256 keypair simulator so the exact same Spring Security JwtDecoder,
 * CustomAuthoritiesConverter (realm_access.roles), and AccountStatusFilter execute identically
 * when running without Docker/Keycloak. Disabled in docker/keycloak mode.
 */
@Configuration
@ConditionalOnProperty(name = "app.auth.mode", havingValue = "local", matchIfMissing = true)
public class LocalJwtConfig {

    private final RSAPublicKey publicKey;
    private final RSAPrivateKey privateKey;

    public LocalJwtConfig() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            KeyPair pair = generator.generateKeyPair();
            this.publicKey = (RSAPublicKey) pair.getPublic();
            this.privateKey = (RSAPrivateKey) pair.getPrivate();
        } catch (Exception e) {
            throw new IllegalStateException("Unable to initialize local RS256 keypair", e);
        }
    }

    @Bean
    public JwtDecoder jwtDecoder() {
        return NimbusJwtDecoder.withPublicKey(this.publicKey).build();
    }

    public String issueAccessToken(String keycloakId, String email, String firstName, String lastName, String role) {
        try {
            Instant now = Instant.now();
            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .issuer("http://localhost:8080/realms/movie-platform")
                    .subject(keycloakId)
                    .issueTime(Date.from(now))
                    .expirationTime(Date.from(now.plusSeconds(7200)))
                    .claim("email", email)
                    .claim("given_name", firstName)
                    .claim("family_name", lastName)
                    .claim("preferred_username", email)
                    .claim("email_verified", true)
                    .claim("realm_access", Map.of("roles", List.of(role)))
                    .build();
            SignedJWT signedJWT = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims);
            signedJWT.sign(new RSASSASigner(this.privateKey));
            return signedJWT.serialize();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to sign local dev JWT", e);
        }
    }
}
