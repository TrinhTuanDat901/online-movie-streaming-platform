package com.movieplatform.repository;

import com.movieplatform.entity.Person;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

public interface PersonRepository extends JpaRepository<Person, UUID> {
    List<Person> findByFullNameIgnoreCase(String fullName);

    @Query("""
            SELECT p FROM Person p
            WHERE (:keyword IS NULL OR :keyword = '' OR
                   LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(p.originalName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (:cursorAt IS NULL OR p.createdAt < :cursorAt OR (p.createdAt = :cursorAt AND p.id < :cursorId))
            ORDER BY p.createdAt DESC, p.id DESC
            """)
    List<Person> findKeysetNext(
            @Param("keyword") String keyword,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );

    @Query("""
            SELECT p FROM Person p
            WHERE (:keyword IS NULL OR :keyword = '' OR
                   LOWER(p.fullName) LIKE LOWER(CONCAT('%', :keyword, '%')) OR
                   LOWER(p.originalName) LIKE LOWER(CONCAT('%', :keyword, '%')))
              AND (p.createdAt > :cursorAt OR (p.createdAt = :cursorAt AND p.id > :cursorId))
            ORDER BY p.createdAt ASC, p.id ASC
            """)
    List<Person> findKeysetPrev(
            @Param("keyword") String keyword,
            @Param("cursorAt") LocalDateTime cursorAt,
            @Param("cursorId") UUID cursorId,
            Limit limit
    );
}
