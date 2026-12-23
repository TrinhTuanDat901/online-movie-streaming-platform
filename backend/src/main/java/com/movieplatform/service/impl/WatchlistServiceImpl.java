package com.movieplatform.service.impl;

import com.movieplatform.dto.request.DomainRequests;
import com.movieplatform.dto.response.CatalogResponses;
import com.movieplatform.dto.response.EngagementResponses;
import com.movieplatform.entity.*;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.*;
import com.movieplatform.service.FilmQueryService;
import com.movieplatform.service.WatchlistService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class WatchlistServiceImpl implements WatchlistService {

    private final WatchlistRepository watchlistRepository;
    private final WatchlistItemRepository watchlistItemRepository;
    private final UserRepository userRepository;
    private final FilmRepository filmRepository;
    private final SystemSettingRepository systemSettingRepository;
    private final FilmQueryService filmQueryService;

    @Override
    @Transactional(readOnly = true)
    public List<EngagementResponses.WatchlistResponse> getMyWatchlists(UUID userId) {
        return watchlistRepository.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(this::mapWatchlist)
                .toList();
    }

    @Override
    @Transactional
    public EngagementResponses.WatchlistResponse createWatchlist(UUID userId, DomainRequests.WatchlistRequest req) {
        String name = sanitizeName(req.getName());
        int maxLists = systemSettingRepository.findBySettingKey("max_watchlists_per_customer")
                .map(s -> Integer.parseInt(s.getSettingValue().trim()))
                .orElse(20);

        if (watchlistRepository.countByUserId(userId) >= maxLists) {
            throw new AppException(ErrorCode.WATCHLIST_LIMIT_REACHED,
                    "Bạn chỉ có thể tạo tối đa " + maxLists + " danh sách phát");
        }
        if (watchlistRepository.existsByUserIdAndNameIgnoreCase(userId, name)) {
            throw new AppException(ErrorCode.WATCHLIST_DUPLICATE_NAME);
        }

        User user = userRepository.findById(userId).orElseThrow(() -> new AppException(ErrorCode.USER_NOT_FOUND));
        Watchlist saved = watchlistRepository.save(Watchlist.builder().user(user).name(name).build());
        return mapWatchlist(saved);
    }

    @Override
    @Transactional
    public EngagementResponses.WatchlistResponse renameWatchlist(UUID userId, UUID watchlistId, DomainRequests.WatchlistRequest req) {
        String name = sanitizeName(req.getName());
        Watchlist wl = watchlistRepository.findById(watchlistId)
                .filter(w -> w.getUser().getId().equals(userId))
                .orElseThrow(() -> new AppException(ErrorCode.WATCHLIST_NOT_FOUND));

        if (watchlistRepository.existsByUserIdAndNameIgnoreCaseAndIdNot(userId, name, watchlistId)) {
            throw new AppException(ErrorCode.WATCHLIST_DUPLICATE_NAME);
        }
        wl.setName(name);
        return mapWatchlist(watchlistRepository.save(wl));
    }

    @Override
    @Transactional
    public void deleteWatchlist(UUID userId, UUID watchlistId) {
        Watchlist wl = watchlistRepository.findById(watchlistId)
                .filter(w -> w.getUser().getId().equals(userId))
                .orElseThrow(() -> new AppException(ErrorCode.WATCHLIST_NOT_FOUND));
        watchlistRepository.delete(wl);
    }

    @Override
    @Transactional
    public boolean toggleFilmInWatchlist(UUID userId, UUID watchlistId, UUID filmId) {
        Watchlist wl = watchlistRepository.findById(watchlistId)
                .filter(w -> w.getUser().getId().equals(userId))
                .orElseThrow(() -> new AppException(ErrorCode.WATCHLIST_NOT_FOUND));

        if (watchlistItemRepository.existsByWatchlistIdAndFilmId(watchlistId, filmId)) {
            watchlistItemRepository.deleteByWatchlistIdAndFilmId(watchlistId, filmId);
            return false;
        }
        Film film = filmRepository.findByIdAndIsDeletedFalse(filmId)
                .orElseThrow(() -> new AppException(ErrorCode.FILM_NOT_FOUND));
        WatchlistItem item = WatchlistItem.builder()
                .id(new WatchlistItemId(watchlistId, filmId))
                .watchlist(wl)
                .film(film)
                .build();
        watchlistItemRepository.save(item);
        return true;
    }

    private EngagementResponses.WatchlistResponse mapWatchlist(Watchlist wl) {
        List<CatalogResponses.FilmSummaryResponse> films = watchlistItemRepository
                .findByWatchlistIdOrderByAddedAtDesc(wl.getId()).stream()
                .filter(item -> !Boolean.TRUE.equals(item.getFilm().getIsDeleted()))
                .map(item -> filmQueryService.mapToSummary(item.getFilm()))
                .toList();

        return EngagementResponses.WatchlistResponse.builder()
                .id(wl.getId())
                .name(wl.getName())
                .filmCount(films.size())
                .films(films)
                .createdAt(wl.getCreatedAt())
                .updatedAt(wl.getUpdatedAt())
                .build();
    }

    private String sanitizeName(String raw) {
        String clean = raw == null ? "" : raw.replaceAll("<[^>]*>", "").trim();
        if (clean.isEmpty() || clean.length() > 60) {
            throw new AppException(ErrorCode.INVALID_KEY, "Tên danh sách phải từ 1 đến 60 ký tự");
        }
        return clean;
    }
}
