package com.movieplatform.entity;

import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.RoleType;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "user_profiles")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class User extends BaseEntity {

    @Column(name = "keycloak_id", nullable = false, unique = true, length = 255)
    private String keycloakId;

    @Column(name = "email", nullable = false, unique = true, length = 254)
    private String email;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "avatar_url", length = 2048)
    private String avatarUrl;

    @Column(name = "gender", length = 20)
    private String gender;

    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 20)
    @Builder.Default
    private RoleType role = RoleType.CUSTOMER;

    @Enumerated(EnumType.STRING)
    @Column(name = "account_status", nullable = false, length = 20)
    @Builder.Default
    private AccountStatus accountStatus = AccountStatus.ACTIVE;

    @Column(name = "is_muted", nullable = false)
    @Builder.Default
    private Boolean isMuted = false;

    @Column(name = "muted_until")
    private LocalDateTime mutedUntil;

    public boolean isCurrentlyMuted() {
        if (!Boolean.TRUE.equals(this.isMuted)) {
            return false;
        }
        return this.mutedUntil == null || this.mutedUntil.isAfter(LocalDateTime.now());
    }

    public void lock() {
        this.accountStatus = AccountStatus.LOCKED;
    }

    public void unlock() {
        this.accountStatus = AccountStatus.ACTIVE;
    }

    public void mute(LocalDateTime until) {
        this.isMuted = true;
        this.mutedUntil = until;
    }

    public void unmute() {
        this.isMuted = false;
        this.mutedUntil = null;
    }

    public String getFullName() {
        return (lastName + " " + firstName).trim();
    }
}
