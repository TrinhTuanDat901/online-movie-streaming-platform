package com.movieplatform.repository;

import com.movieplatform.entity.User;
import com.movieplatform.enums.AccountStatus;
import com.movieplatform.enums.RoleType;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserRepository extends JpaRepository<User, UUID> {
    Optional<User> findByKeycloakId(String keycloakId);
    Optional<User> findByEmailIgnoreCase(String email);
    boolean existsByEmailIgnoreCase(String email);
    long countByRole(RoleType role);
    List<User> findTop5ByRoleOrderByCreatedAtDesc(RoleType role);

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (:status IS NULL OR u.accountStatus = :status)
              AND (:keyword IS NULL OR :keyword = '' OR
                   LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(u.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(u.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   CAST(u.id AS string) LIKE CONCAT('%', :keyword, '%'))
              AND (:cursorAt IS NULL OR u.createdAt < :cursorAt OR (u.createdAt = :cursorAt AND u.id < :cursorId))
            ORDER BY u.createdAt DESC, u.id DESC
            """)
    List<User> searchCustomersNext(
            @Param("role") RoleType role,
            @Param("keyword") String keyword,
            @Param("status") AccountStatus status,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT u FROM User u
            WHERE u.role = :role
              AND (:status IS NULL OR u.accountStatus = :status)
              AND (:keyword IS NULL OR :keyword = '' OR
                   LOWER(u.email) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(u.firstName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(u.lastName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   CAST(u.id AS string) LIKE CONCAT('%', :keyword, '%'))
              AND (u.createdAt > :cursorAt OR (u.createdAt = :cursorAt AND u.id > :cursorId))
            ORDER BY u.createdAt ASC, u.id ASC
            """)
    List<User> searchCustomersPrev(
            @Param("role") RoleType role,
            @Param("keyword") String keyword,
            @Param("status") AccountStatus status,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );
}
