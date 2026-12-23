package com.movieplatform.repository;

import com.movieplatform.entity.Film;
import com.movieplatform.enums.FilmFormat;
import com.movieplatform.enums.Visibility;
import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface FilmRepository extends JpaRepository<Film, UUID>, JpaSpecificationExecutor<Film> {
    Optional<Film> findBySlugAndVisibilityAndIsDeletedFalse(String slug, Visibility visibility);
    Optional<Film> findByIdAndIsDeletedFalse(UUID id);
    boolean existsBySlug(String slug);
    boolean existsBySlugAndIdNot(String slug, UUID id);
    long countByVisibilityAndIsDeletedFalse(Visibility visibility);
    List<Film> findByVisibilityAndIsDeletedFalseOrderByUpdatedAtDesc(Visibility visibility, Limit limit);
    List<Film> findTop10ByVisibilityAndIsDeletedFalseOrderByViewCountDesc(Visibility visibility);
    List<Film> findTop12ByVisibilityAndIsDeletedFalseAndFormatOrderByUpdatedAtDesc(Visibility visibility, FilmFormat format);
    List<Film> findByVisibilityAndIsDeletedFalse(Visibility visibility);

    @Query("SELECT COALESCE(SUM(f.viewCount), 0) FROM Film f WHERE f.isDeleted = false")
    long sumTotalViews();

    @Query("SELECT COUNT(f) FROM Film f JOIN f.genres g WHERE g.id = :genreId AND f.visibility = 'PUBLISHED' AND f.isDeleted = false")
    long countPublishedByGenreId(@Param("genreId") UUID genreId);

    @Query("SELECT COUNT(f) FROM Film f JOIN f.countries c WHERE c.id = :countryId AND f.visibility = 'PUBLISHED' AND f.isDeleted = false")
    long countPublishedByCountryId(@Param("countryId") UUID countryId);

    @Query("SELECT COUNT(f) FROM Film f JOIN f.topics t WHERE t.id = :topicId AND f.visibility = 'PUBLISHED' AND f.isDeleted = false")
    long countPublishedByTopicId(@Param("topicId") UUID topicId);

    @Query("SELECT COUNT(f) FROM Film f JOIN f.genres g WHERE g.id = :genreId")
    long countAnyByGenreId(@Param("genreId") UUID genreId);

    @Query("SELECT COUNT(f) FROM Film f JOIN f.countries c WHERE c.id = :countryId")
    long countAnyByCountryId(@Param("countryId") UUID countryId);

    @Query("SELECT COUNT(f) FROM Film f JOIN f.topics t WHERE t.id = :topicId")
    long countAnyByTopicId(@Param("topicId") UUID topicId);
}
