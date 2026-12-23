package com.movieplatform.client;

import com.movieplatform.entity.Film;
import com.movieplatform.entity.Person;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.*;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.util.*;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.search.mode", havingValue = "meilisearch")
public class MeilisearchClientImpl implements SearchEngineClient {

    @Value("${app.search.meili-url:http://localhost:7700}")
    private String meiliUrl;

    @Value("${app.search.meili-api-key:}")
    private String apiKey;

    private final RestTemplate restTemplate = new RestTemplate();

    @Override
    public void syncFilmDocument(Film film) {
        try {
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("id", film.getId().toString());
            doc.put("viTitle", film.getViTitle());
            doc.put("viTitleAscii", DatabaseSearchEngineClientImpl.normalizeVietnamese(film.getViTitle()));
            doc.put("originalTitle", film.getOriginalTitle() != null ? film.getOriginalTitle() : "");
            doc.put("slug", film.getSlug());
            doc.put("synopsis", film.getSynopsis() != null ? film.getSynopsis() : "");
            doc.put("format", film.getFormat().name());
            doc.put("releaseYear", film.getReleaseYear());
            doc.put("visibility", film.getVisibility().name());
            doc.put("isDeleted", film.getIsDeleted());

            postJson("/indexes/films_index/documents", List.of(doc));
        } catch (Exception e) {
            log.warn("Meilisearch film sync failed: {}", e.getMessage());
        }
    }

    @Override
    public void syncPersonDocument(Person person) {
        try {
            Map<String, Object> doc = new LinkedHashMap<>();
            doc.put("id", person.getId().toString());
            doc.put("fullName", person.getFullName());
            doc.put("fullNameAscii", DatabaseSearchEngineClientImpl.normalizeVietnamese(person.getFullName()));
            doc.put("originalName", person.getOriginalName() != null ? person.getOriginalName() : "");
            doc.put("roleType", person.getRoleType().name());
            postJson("/indexes/people_index/documents", List.of(doc));
        } catch (Exception e) {
            log.warn("Meilisearch person sync failed: {}", e.getMessage());
        }
    }

    @Override
    public void deleteDocument(String indexName, UUID documentId) {
        try {
            HttpHeaders headers = buildHeaders();
            restTemplate.exchange(
                    meiliUrl + "/indexes/" + indexName + "/documents/" + documentId,
                    HttpMethod.DELETE, new HttpEntity<>(headers), Void.class);
        } catch (Exception e) {
            log.warn("Meilisearch delete failed: {}", e.getMessage());
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<UUID> searchFilmIds(String keyword) {
        try {
            Map<String, Object> body = Map.of(
                    "q", keyword,
                    "limit", 50,
                    "filter", "visibility = PUBLISHED AND isDeleted = false"
            );
            ResponseEntity<Map> res = restTemplate.exchange(
                    meiliUrl + "/indexes/films_index/search",
                    HttpMethod.POST, new HttpEntity<>(body, buildHeaders()), Map.class);
            return extractIds(res.getBody());
        } catch (Exception e) {
            log.warn("Meilisearch film search failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<UUID> searchPersonIds(String keyword) {
        try {
            Map<String, Object> body = Map.of("q", keyword, "limit", 30);
            ResponseEntity<Map> res = restTemplate.exchange(
                    meiliUrl + "/indexes/people_index/search",
                    HttpMethod.POST, new HttpEntity<>(body, buildHeaders()), Map.class);
            return extractIds(res.getBody());
        } catch (Exception e) {
            log.warn("Meilisearch person search failed: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    @SuppressWarnings("unchecked")
    private List<UUID> extractIds(Map body) {
        if (body == null || !(body.get("hits") instanceof List<?> hits)) return Collections.emptyList();
        List<UUID> ids = new ArrayList<>();
        for (Object hitObj : hits) {
            if (hitObj instanceof Map<?, ?> hit && hit.get("id") != null) {
                try {
                    ids.add(UUID.fromString(hit.get("id").toString()));
                } catch (IllegalArgumentException ignored) {}
            }
        }
        return ids;
    }

    private void postJson(String path, Object payload) {
        restTemplate.exchange(meiliUrl + path, HttpMethod.POST, new HttpEntity<>(payload, buildHeaders()), String.class);
    }

    private HttpHeaders buildHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (apiKey != null && !apiKey.isBlank()) {
            headers.setBearerAuth(apiKey);
        }
        return headers;
    }
}
