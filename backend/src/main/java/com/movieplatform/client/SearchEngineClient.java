package com.movieplatform.client;

import com.movieplatform.entity.Film;
import com.movieplatform.entity.Person;

import java.util.List;
import java.util.UUID;

public interface SearchEngineClient {
    void syncFilmDocument(Film film);
    void syncPersonDocument(Person person);
    void deleteDocument(String indexName, UUID documentId);
    List<UUID> searchFilmIds(String keyword);
    List<UUID> searchPersonIds(String keyword);
}
