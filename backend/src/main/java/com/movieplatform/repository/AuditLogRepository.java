package com.movieplatform.repository;

import com.movieplatform.entity.AuditLog;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    List<AuditLog> findTop20ByOrderByCreatedAtDesc();

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (:cursorAt IS NULL OR a.createdAt < :cursorAt OR (a.createdAt = :cursorAt AND a.id < :cursorId))
            ORDER BY a.createdAt DESC, a.id DESC
            """)
    List<AuditLog> findKeysetNext(
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT a FROM AuditLog a
            WHERE (a.createdAt > :cursorAt OR (a.createdAt = :cursorAt AND a.id > :cursorId))
            ORDER BY a.createdAt ASC, a.id ASC
            """)
    List<AuditLog> findKeysetPrev(
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );
}
