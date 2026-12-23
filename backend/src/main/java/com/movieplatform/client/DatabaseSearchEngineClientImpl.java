package com.movieplatform.client;

import com.movieplatform.entity.Film;
import com.movieplatform.entity.Person;
import com.movieplatform.enums.Visibility;
import com.movieplatform.repository.FilmCreditRepository;
import com.movieplatform.repository.FilmRepository;
import com.movieplatform.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.text.Normalizer;
import java.util.*;

@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.search.mode", havingValue = "database", matchIfMissing = true)
public class DatabaseSearchEngineClientImpl implements SearchEngineClient {

    private final FilmRepository filmRepository;
    private final PersonRepository personRepository;
    private final FilmCreditRepository filmCreditRepository;

    @Override
    public void syncFilmDocument(Film film) {
        // Database-backed search reads directly from PostgreSQL/H2
    }

    @Override
    public void syncPersonDocument(Person person) {
        // Database-backed search reads directly from PostgreSQL/H2
    }

    @Override
    public void deleteDocument(String indexName, UUID documentId) {
        // No-op in DB fallback
    }

    @Override
    public List<UUID> searchFilmIds(String keyword) {
        String normQuery = normalizeVietnamese(keyword);
        if (normQuery.isBlank()) return Collections.emptyList();

        List<Film> published = filmRepository.findByVisibilityAndIsDeletedFalse(Visibility.PUBLISHED);
        Map<UUID, Integer> scored = new LinkedHashMap<>();

        for (Film f : published) {
            int score = 0;
            String vi = normalizeVietnamese(f.getViTitle());
            String orig = normalizeVietnamese(f.getOriginalTitle());
            String syn = normalizeVietnamese(f.getSynopsis());

            if (vi.startsWith(normQuery) || orig.startsWith(normQuery)) score += 100;
            else if (vi.contains(normQuery) || orig.contains(normQuery)) score += 60;
            else if (syn.contains(normQuery)) score += 20;

            if (score == 0) {
                boolean castMatch = filmCreditRepository.findByFilmIdOrderByBillingOrderAsc(f.getId()).stream()
                        .anyMatch(c -> normalizeVietnamese(c.getPerson().getFullName()).contains(normQuery)
                                || normalizeVietnamese(c.getPerson().getOriginalName()).contains(normQuery));
                if (castMatch) score += 45;
            }

            if (score > 0) {
                scored.put(f.getId(), score);
            }
        }

        return scored.entrySet().stream()
                .sorted((a, b) -> Integer.compare(b.getValue(), a.getValue()))
                .map(Map.Entry::getKey)
                .toList();
    }

    @Override
    public List<UUID> searchPersonIds(String keyword) {
        String normQuery = normalizeVietnamese(keyword);
        if (normQuery.isBlank()) return Collections.emptyList();

        return personRepository.findAll().stream()
                .filter(p -> normalizeVietnamese(p.getFullName()).contains(normQuery)
                        || normalizeVietnamese(p.getOriginalName()).contains(normQuery))
                .map(Person::getId)
                .toList();
    }

    public static String normalizeVietnamese(String input) {
        if (input == null) return "";
        String lower = input.trim().toLowerCase(Locale.ROOT)
                .replace('đ', 'd')
                .replace('Đ', 'd');
        String decomposed = Normalizer.normalize(lower, Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{InCombiningDiacriticalMarks}+", "");
    }
}
