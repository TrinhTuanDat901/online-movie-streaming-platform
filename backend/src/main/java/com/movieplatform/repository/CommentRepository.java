package com.movieplatform.repository;

import com.movieplatform.entity.Comment;
import com.movieplatform.enums.CommentStatus;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface CommentRepository extends JpaRepository<Comment, UUID> {
    List<Comment> findByParentCommentIdAndStatusInOrderByCreatedAtAsc(
            UUID parentCommentId, List<CommentStatus> statuses);
    List<Comment> findTop10ByUserIdOrderByCreatedAtDesc(UUID userId);
    long countByStatus(CommentStatus status);
    long countByUserId(UUID userId);

    @Query("""
            SELECT c FROM Comment c
            WHERE c.film.id = :filmId
              AND c.parentComment IS NULL
              AND c.status IN :statuses
              AND (:cursorAt IS NULL OR c.createdAt < :cursorAt OR (c.createdAt = :cursorAt AND c.id < :cursorId))
            ORDER BY c.createdAt DESC, c.id DESC
            """)
    List<Comment> findFilmCommentsKeysetNext(
            @Param("filmId") UUID filmId,
            @Param("statuses") List<CommentStatus> statuses,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT c FROM Comment c
            WHERE c.film.id = :filmId
              AND c.parentComment IS NULL
              AND c.status IN :statuses
              AND (c.createdAt > :cursorAt OR (c.createdAt = :cursorAt AND c.id > :cursorId))
            ORDER BY c.createdAt ASC, c.id ASC
            """)
    List<Comment> findFilmCommentsKeysetPrev(
            @Param("filmId") UUID filmId,
            @Param("statuses") List<CommentStatus> statuses,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT c FROM Comment c
            WHERE (:status IS NULL OR c.status = :status)
              AND (:keyword IS NULL OR :keyword = '' OR
                   LOWER(c.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(c.film.viTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(c.user.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:cursorAt IS NULL OR c.createdAt < :cursorAt OR (c.createdAt = :cursorAt AND c.id < :cursorId))
            ORDER BY c.createdAt DESC, c.id DESC
            """)
    List<Comment> searchModerationKeysetNext(
            @Param("status") CommentStatus status,
            @Param("keyword") String keyword,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT c FROM Comment c
            WHERE (:status IS NULL OR c.status = :status)
              AND (:keyword IS NULL OR :keyword = '' OR
                   LOWER(c.content) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(c.film.viTitle) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(c.user.email) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (c.createdAt > :cursorAt OR (c.createdAt = :cursorAt AND c.id > :cursorId))
            ORDER BY c.createdAt ASC, c.id ASC
            """)
    List<Comment> searchModerationKeysetPrev(
            @Param("status") CommentStatus status,
            @Param("keyword") String keyword,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("SELECT c.film.id, COUNT(c) FROM Comment c WHERE c.status = 'PUBLISHED' AND c.film.visibility = 'PUBLISHED' AND c.film.isDeleted = false GROUP BY c.film.id ORDER BY COUNT(c) DESC")
    List<Object[]> findTopCommentedFilmIds(Limit limit);
}
