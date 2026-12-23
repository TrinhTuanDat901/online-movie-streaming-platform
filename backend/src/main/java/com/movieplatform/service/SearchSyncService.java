package com.movieplatform.service;

import com.movieplatform.entity.Film;
import com.movieplatform.entity.Person;

import java.util.UUID;

public interface SearchSyncService {
    void syncFilmDocument(Film film);
    void syncPersonDocument(Person person);
    void removeFilmDocument(UUID filmId);
    void removePersonDocument(UUID personId);
}
