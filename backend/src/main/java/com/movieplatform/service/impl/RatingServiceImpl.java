package com.movieplatform.service.impl;

import com.movieplatform.client.RedisCacheClient;
import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.Film;
import com.movieplatform.entity.Rating;
import com.movieplatform.entity.User;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.FilmRepository;
import com.movieplatform.repository.RatingRepository;
import com.movieplatform.repository.UserRepository;
import com.movieplatform.service.RatingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class RatingServiceImpl implements RatingService {

    private final RatingRepository ratingRepository;
    private final UserRepository userRepository;
    private final FilmRepository filmRepository;
    private final RedisCacheClient redisCacheClient;

    @Override
    @Transactional
    public EngagementResponses.RatingResponse submitRating(UUID userId, UUID filmId, DomainRequests.RatingRequest req) {
        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));

        Rating rating = ratingRepository.findByUserIdAndFilmId(userId, filmId)
                .orElseGet(() -> Rating.builder().user(user).film(film).build());
        rating.setScore(req.getScore());
        if (req.getReviewText() != null) {
            rating.setReviewText(req.getReviewText().replaceAll("<[^>]*>", "").trim());
        }
        Rating saved = ratingRepository.saveAndFlush(rating);
        BigDecimal avg = recalculateAverageRating(filmId);

        return EngagementResponses.RatingResponse.builder()
                .id(saved.getId())
                .filmId(filmId)
                .userId(userId)
                .authorName(user.getFullName())
                .score(saved.getScore())
                .reviewText(saved.getReviewText())
                .updatedFilmAverageRating(avg)
                .updatedAt(saved.getUpdatedAt())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public List<EngagementResponses.RatingResponse> getRatingsForFilm(UUID filmId) {
        return ratingRepository.findByFilmIdOrderByUpdatedAtDesc(filmId).stream()
                .map(r -> EngagementResponses.RatingResponse.builder()
                        .id(r.getId())
                        .filmId(filmId)
                        .userId(r.getUser().getId())
                        .authorName(r.getUser().getFullName())
                        .score(r.getScore())
                        .reviewText(r.getReviewText())
                        .updatedAt(r.getUpdatedAt())
                        .build())
                .toList();
    }

    @Override
    @Transactional
    public BigDecimal recalculateAverageRating(UUID filmId) {
        Film film = filmRepository.findById(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        Double avg = ratingRepository.calculateAverageScoreByFilmId(filmId);
        BigDecimal rounded = avg == null
                ? BigDecimal.ZERO.setScale(1, RoundingMode.HALF_UP)
                : BigDecimal.valueOf(avg).setScale(1, RoundingMode.HALF_UP);
        film.setAverageRating(rounded);
        filmRepository.save(film);
        redisCacheClient.evictByPrefix("cache:homepage:");
        return rounded;
    }

    @Override
    @Transactional
    public void deleteUserRating(UUID userId, UUID filmId) {
        ratingRepository.deleteByUserIdAndFilmId(userId, filmId);
        recalculateAverageRating(filmId);
    }
}
