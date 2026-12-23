package com.movieplatform.service.impl;

import com.movieplatform.client.SearchEngineClient;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.Person;
import com.movieplatform.service.SearchSyncService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class SearchSyncServiceImpl implements SearchSyncService {

    private final SearchEngineClient searchEngineClient;

    @Override
    public void syncFilmDocument(Film film) {
        searchEngineClient.syncFilmDocument(film);
    }

    @Override
    public void syncPersonDocument(Person person) {
        searchEngineClient.syncPersonDocument(person);
    }

    @Override
    public void removeFilmDocument(UUID filmId) {
        searchEngineClient.deleteDocument("films_index", filmId);
    }

    @Override
    public void removePersonDocument(UUID personId) {
        searchEngineClient.deleteDocument("people_index", personId);
    }
}
