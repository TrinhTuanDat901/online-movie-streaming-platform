package com.movieplatform.repository;

import com.movieplatform.entity.FilmCredit;
import com.movieplatform.entity.FilmCreditId;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface FilmCreditRepository extends JpaRepository<FilmCredit, FilmCreditId> {
    List<FilmCredit> findByFilmIdOrderByBillingOrderAsc(UUID filmId);
    List<FilmCredit> findByPersonIdOrderByBillingOrderAsc(UUID personId);
    void deleteByPersonId(UUID personId);
    void deleteByFilmId(UUID filmId);
    long countByPersonId(UUID personId);
}
