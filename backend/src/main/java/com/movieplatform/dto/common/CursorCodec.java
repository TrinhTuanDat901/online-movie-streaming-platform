package com.movieplatform.dto.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.movieplatform.enums.CursorDirection;
import com.movieplatform.exception.AppException;
import com.movieplatform.exception.ErrorCode;
import com.movieplatform.repository.SystemSettingRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.function.Function;

@Component
@RequiredArgsConstructor
public class CursorCodec {

    public static final int MAX_PAGE_SIZE = 50;
    public static final int FALLBACK_CATALOG_PAGE_SIZE = 20;
    public static final int FALLBACK_ADMIN_PAGE_SIZE = 20;

    private final ObjectMapper objectMapper;
    private final SystemSettingRepository systemSettingRepository;

    public int resolvePageSize(Integer requestedSize, int defaultFallback) {
        int defaultSize = systemSettingRepository.findBySettingKey("default_page_size")
                .map(s -> {
                    try {
                        int parsed = Integer.parseInt(s.getSettingValue().trim());
                        return parsed > 0 ? Math.min(parsed, MAX_PAGE_SIZE) : defaultFallback;
                    } catch (NumberFormatException e) {
                        return defaultFallback;
                    }
                })
                .orElse(defaultFallback);

        if (requestedSize == null || requestedSize <= 0) {
            return Math.min(defaultSize, MAX_PAGE_SIZE);
        }
        return Math.min(requestedSize, MAX_PAGE_SIZE);
    }

    public CursorDirection resolveDirection(CursorDirection direction) {
        return direction == null ? CursorDirection.NEXT : direction;
    }

    public String encode(String sortKey, Object sortValue, UUID id) {
        try {
            Object serializedVal = sortValue instanceof LocalDateTime dt ? dt.toString() : sortValue;
            CursorPayload payload = new CursorPayload(sortKey, serializedVal, id);
            byte[] jsonBytes = objectMapper.writeValueAsBytes(payload);
            return Base64.getUrlEncoder().withoutPadding().encodeToString(jsonBytes);
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Không thể mã hóa con trỏ phân trang");
        }
    }

    public CursorPayload decode(String cursor, String expectedSortKey) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }
        try {
            byte[] decoded = Base64.getUrlDecoder().decode(cursor.trim());
            CursorPayload payload = objectMapper.readValue(new String(decoded, StandardCharsets.UTF_8), CursorPayload.class);
            if (payload == null || payload.id() == null || payload.sortKey() == null) {
                throw new AppException(ErrorCode.INVALID_KEY, "Cursor phân trang không hợp lệ");
            }
            if (expectedSortKey != null && !expectedSortKey.equals(payload.sortKey())) {
                throw new AppException(ErrorCode.INVALID_KEY, "Cursor không khớp với kiểu sắp xếp hiện tại");
            }
            return payload;
        } catch (AppException e) {
            throw e;
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Cursor phân trang bị lỗi định dạng");
        }
    }

    public LocalDateTime asDateTime(CursorPayload payload) {
        if (payload == null || payload.sortValue() == null) {
            throw new AppException(ErrorCode.INVALID_KEY, "Cursor thiếu giá trị thời gian");
        }
        try {
            return LocalDateTime.parse(payload.sortValue().toString());
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Giá trị thời gian trong cursor không hợp lệ");
        }
    }

    public Long asLong(CursorPayload payload) {
        if (payload == null || payload.sortValue() == null) return 0L;
        if (payload.sortValue() instanceof Number n) return n.longValue();
        try {
            return Long.parseLong(payload.sortValue().toString());
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Giá trị số nguyên trong cursor không hợp lệ");
        }
    }

    public Integer asInteger(CursorPayload payload) {
        if (payload == null || payload.sortValue() == null) return 0;
        if (payload.sortValue() instanceof Number n) return n.intValue();
        try {
            return Integer.parseInt(payload.sortValue().toString());
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Giá trị năm trong cursor không hợp lệ");
        }
    }

    public BigDecimal asBigDecimal(CursorPayload payload) {
        if (payload == null || payload.sortValue() == null) return BigDecimal.ZERO;
        try {
            return new BigDecimal(payload.sortValue().toString());
        } catch (Exception e) {
            throw new AppException(ErrorCode.INVALID_KEY, "Giá trị điểm đánh giá trong cursor không hợp lệ");
        }
    }

    /**
     * Converts a `size + 1` fetched keyset slice into a normalized CursorPageResponse<R>.
     * When `direction == PREV` and a cursor was supplied, the repository fetched in reversed order
     * so we trim the extra lookahead record and reverse back into canonical descending display order.
     */
    public <E, R> CursorPageResponse<R> buildPage(
            List<E> fetchedPlusOne,
            int pageSize,
            boolean hasCursor,
            CursorDirection direction,
            String sortKey,
            Function<E, Object> sortValueExtractor,
            Function<E, UUID> idExtractor,
            Function<E, R> mapper
    ) {
        CursorDirection dir = resolveDirection(direction);
        boolean hasExtra = fetchedPlusOne.size() > pageSize;
        List<E> slice = new ArrayList<>(hasExtra ? fetchedPlusOne.subList(0, pageSize) : fetchedPlusOne);

        boolean hasNext;
        boolean hasPrevious;

        if (dir == CursorDirection.PREV && hasCursor) {
            Collections.reverse(slice);
            hasPrevious = hasExtra;
            hasNext = !slice.isEmpty();
        } else {
            hasNext = hasExtra;
            hasPrevious = hasCursor;
        }

        if (slice.isEmpty()) {
            return CursorPageResponse.empty(pageSize);
        }

        E first = slice.get(0);
        E last = slice.get(slice.size() - 1);

        String prevCursor = hasPrevious ? encode(sortKey, sortValueExtractor.apply(first), idExtractor.apply(first)) : null;
        String nextCursor = hasNext ? encode(sortKey, sortValueExtractor.apply(last), idExtractor.apply(last)) : null;

        List<R> items = slice.stream().map(mapper).toList();
        return new CursorPageResponse<>(items, pageSize, nextCursor, prevCursor, hasNext, hasPrevious);
    }
}
