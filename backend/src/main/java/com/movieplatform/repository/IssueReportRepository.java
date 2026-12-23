package com.movieplatform.repository;

import com.movieplatform.entity.IssueReport;
import com.movieplatform.enums.IssueCategory;
import com.movieplatform.enums.IssueStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface IssueReportRepository extends JpaRepository<IssueReport, UUID> {
    long countByStatus(IssueStatus status);
    List<IssueReport> findTop5ByStatusOrderByCreatedAtDesc(IssueStatus status);
    List<IssueReport> findTop10ByReporterIdOrderByCreatedAtDesc(UUID reporterId);
    List<IssueReport> findByStreamingSourceIdAndStatusIn(UUID streamingSourceId, List<IssueStatus> statuses);

    @Query("""
            SELECT r FROM IssueReport r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:category IS NULL OR r.issueCategory = :category)
              AND (:cursorAt IS NULL OR r.createdAt < :cursorAt OR (r.createdAt = :cursorAt AND r.id < :cursorId))
            ORDER BY r.createdAt DESC, r.id DESC
            """)
    List<IssueReport> findKeysetNext(
            @Param("status") IssueStatus status,
            @Param("category") IssueCategory category,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT r FROM IssueReport r
            WHERE (:status IS NULL OR r.status = :status)
              AND (:category IS NULL OR r.issueCategory = :category)
              AND (r.createdAt > :cursorAt OR (r.createdAt = :cursorAt AND r.id > :cursorId))
            ORDER BY r.createdAt ASC, r.id ASC
            """)
    List<IssueReport> findKeysetPrev(
            @Param("status") IssueStatus status,
            @Param("category") IssueCategory category,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );
}
