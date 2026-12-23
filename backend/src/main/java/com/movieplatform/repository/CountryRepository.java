package com.movieplatform.repository;

import com.movieplatform.entity.Country;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface CountryRepository extends JpaRepository<Country, UUID> {
    List<Country> findByIsHiddenFalseOrderByDisplayOrderAscNameAsc();
    List<Country> findAllByOrderByDisplayOrderAscNameAsc();
    Optional<Country> findBySlug(String slug);
    boolean existsBySlug(String slug);
    boolean existsByNameIgnoreCase(String name);
}
