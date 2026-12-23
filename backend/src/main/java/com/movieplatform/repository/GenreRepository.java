package com.movieplatform.repository;

import com.movieplatform.entity.Genre;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface GenreRepository extends JpaRepository<Genre, UUID> {
    List<Genre> findByIsHiddenFalseOrderByDisplayOrderAscNameAsc();
    List<Genre> findAllByOrderByDisplayOrderAscNameAsc();
    Optional<Genre> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsByNameIgnoreCase(String name);
}
