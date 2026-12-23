package com.movieplatform.dto.common;

import java.util.List;

public record CursorPageResponse<T>(
        List<T> items,
        int size,
        String nextCursor,
        String prevCursor,
        boolean hasNext,
        boolean hasPrevious
) {
    public static <T> CursorPageResponse<T> empty(int size) {
        return new CursorPageResponse<>(List.of(), size, null, null, false, false);
    }
}
