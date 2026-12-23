package com.movieplatform.repository;

import com.movieplatform.dto.common.CursorCodec;
import com.movieplatform.dto.common.CursorPayload;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.entity.*;
import com.movieplatform.enums.*;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.persistence.criteria.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Repository
@RequiredArgsConstructor
public class FilmKeysetRepository {

    @PersistenceContext
    private EntityManager em;

    private final CursorCodec cursorCodec;

    public List<Film> fetchPublicCatalogKeyset(
            DomainRequests.FilmFilterRequest filter,
            String sortKey,
            CursorPayload cursor,
            CursorDirection direction,
            int limitPlusOne
    ) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Film> cq = cb.createQuery(Film.class);
        Root<Film> root = cq.from(Film.class);
        cq.distinct(true);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.equal(root.get("visibility"), Visibility.PUBLISHED));
        predicates.add(cb.isFalse(root.get("isDeleted")));

        if (filter != null) {
            if (filter.getFormat() != null) {
                predicates.add(cb.equal(root.get("format"), filter.getFormat()));
            }
            if (filter.getGenre() != null && !filter.getGenre().isBlank()) {
                Join<Film, Genre> g = root.join("genres", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(g.get("slug")), filter.getGenre().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.getCountry() != null && !filter.getCountry().isBlank()) {
                Join<Film, Country> c = root.join("countries", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(c.get("slug")), filter.getCountry().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.getTopic() != null && !filter.getTopic().isBlank()) {
                Join<Film, Topic> t = root.join("topics", JoinType.INNER);
                predicates.add(cb.equal(cb.lower(t.get("slug")), filter.getTopic().trim().toLowerCase(Locale.ROOT)));
            }
            if (filter.getYear() != null) {
                predicates.add(cb.equal(root.get("releaseYear"), filter.getYear()));
            }
            if (filter.getAgeRating() != null && !filter.getAgeRating().isBlank()) {
                List<String> equivalentRatings = expandAgeRatingAliases(filter.getAgeRating());
                predicates.add(root.get("ageRating").in(equivalentRatings));
            }
            if (filter.getAudioVersion() != null) {
                Subquery<UUID> sub = cq.subquery(UUID.class);
                Root<StreamingSource> src = sub.from(StreamingSource.class);
                Join<StreamingSource, Film> sf = src.join("film", JoinType.LEFT);
                Join<StreamingSource, Episode> se = src.join("episode", JoinType.LEFT);
                Join<Episode, Season> ses = se.join("season", JoinType.LEFT);
                Join<Season, Film> sef = ses.join("film", JoinType.LEFT);
                sub.select(src.get("id")).where(
                        cb.isTrue(src.get("isActive")),
                        cb.equal(src.get("audioVersion"), filter.getAudioVersion()),
                        cb.or(
                                cb.equal(sf.get("id"), root.get("id")),
                                cb.equal(sef.get("id"), root.get("id"))
                        )
                );
                predicates.add(cb.exists(sub));
            }
        }

        boolean reverseOrder = (direction == CursorDirection.PREV && cursor != null);
        applySortAndKeyset(cb, cq, root, predicates, sortKey, cursor, reverseOrder);

        cq.where(predicates.toArray(new Predicate[0]));
        return em.createQuery(cq).setMaxResults(limitPlusOne).getResultList();
    }

    public List<Film> fetchStaffCatalogKeyset(
            String keyword,
            FilmFormat format,
            Visibility visibility,
            CursorPayload cursor,
            CursorDirection direction,
            int limitPlusOne
    ) {
        CriteriaBuilder cb = em.getCriteriaBuilder();
        CriteriaQuery<Film> cq = cb.createQuery(Film.class);
        Root<Film> root = cq.from(Film.class);

        List<Predicate> predicates = new ArrayList<>();
        predicates.add(cb.isFalse(root.get("isDeleted")));

        if (format != null) {
            predicates.add(cb.equal(root.get("format"), format));
        }
        if (visibility != null) {
            predicates.add(cb.equal(root.get("visibility"), visibility));
        }
        if (keyword != null && !keyword.isBlank()) {
            String pattern = "%" + keyword.trim().toLowerCase(Locale.ROOT) + "%";
            predicates.add(cb.or(
                    cb.like(cb.lower(root.get("viTitle")), pattern),
                    cb.like(cb.lower(root.get("originalTitle")), pattern),
                    cb.like(cb.lower(root.get("slug")), pattern)
            ));
        }

        boolean reverseOrder = (direction == CursorDirection.PREV && cursor != null);
        applySortAndKeyset(cb, cq, root, predicates, "updated", cursor, reverseOrder);

        cq.where(predicates.toArray(new Predicate[0]));
        return em.createQuery(cq).setMaxResults(limitPlusOne).getResultList();
    }

    private void applySortAndKeyset(
            CriteriaBuilder cb,
            CriteriaQuery<Film> cq,
            Root<Film> root,
            List<Predicate> predicates,
            String sortKey,
            CursorPayload cursor,
            boolean reverseOrder
    ) {
        Path<UUID> idPath = root.get("id");
        switch (sortKey) {
            case "views" -> {
                Path<Long> col = root.get("viewCount");
                if (cursor != null) {
                    Long val = cursorCodec.asLong(cursor);
                    predicates.add(buildKeysetPredicate(cb, col, idPath, val, cursor.id(), reverseOrder));
                }
                cq.orderBy(reverseOrder
                        ? List.of(cb.asc(col), cb.asc(idPath))
                        : List.of(cb.desc(col), cb.desc(idPath)));
            }
            case "rating" -> {
                Path<BigDecimal> col = root.get("averageRating");
                if (cursor != null) {
                    BigDecimal val = cursorCodec.asBigDecimal(cursor);
                    predicates.add(buildKeysetPredicate(cb, col, idPath, val, cursor.id(), reverseOrder));
                }
                cq.orderBy(reverseOrder
                        ? List.of(cb.asc(col), cb.asc(idPath))
                        : List.of(cb.desc(col), cb.desc(idPath)));
            }
            case "year" -> {
                Expression<Integer> col = cb.coalesce(root.get("releaseYear"), 0);
                if (cursor != null) {
                    Integer val = cursorCodec.asInteger(cursor);
                    predicates.add(buildKeysetPredicate(cb, col, idPath, val, cursor.id(), reverseOrder));
                }
                cq.orderBy(reverseOrder
                        ? List.of(cb.asc(col), cb.asc(idPath))
                        : List.of(cb.desc(col), cb.desc(idPath)));
            }
            default -> {
                Path<LocalDateTime> col = root.get("updatedAt");
                if (cursor != null) {
                    LocalDateTime val = cursorCodec.asDateTime(cursor);
                    predicates.add(buildKeysetPredicate(cb, col, idPath, val, cursor.id(), reverseOrder));
                }
                cq.orderBy(reverseOrder
                        ? List.of(cb.asc(col), cb.asc(idPath))
                        : List.of(cb.desc(col), cb.desc(idPath)));
            }
        }
    }

    private <Y extends Comparable<? super Y>> Predicate buildKeysetPredicate(
            CriteriaBuilder cb,
            Expression<Y> sortExpr,
            Path<UUID> idPath,
            Y cursorVal,
            UUID cursorId,
            boolean reverseOrder
    ) {
        if (reverseOrder) {
            return cb.or(
                    cb.greaterThan(sortExpr, cursorVal),
                    cb.and(cb.equal(sortExpr, cursorVal), cb.greaterThan(idPath, cursorId))
            );
        }
        return cb.or(
                cb.lessThan(sortExpr, cursorVal),
                cb.and(cb.equal(sortExpr, cursorVal), cb.lessThan(idPath, cursorId))
        );
    }

    public static List<String> expandAgeRatingAliases(String input) {
        String norm = input.trim();
        return switch (norm.toUpperCase(Locale.ROOT)) {
            case "P", "MỌI ĐỘ TUỔI", "MOI DO TUOI" -> List.of("Mọi độ tuổi", "P");
            case "T13", "13+" -> List.of("13+", "T13");
            case "T16", "16+" -> List.of("16+", "T16");
            case "T18", "18+" -> List.of("18+", "T18");
            default -> List.of(norm);
        };
    }
}
