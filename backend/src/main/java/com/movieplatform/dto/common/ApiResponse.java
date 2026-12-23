package com.movieplatform.dto.common;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ApiResponse<T> {
    @Builder.Default
    private int code = 1000;
    private String message;
    private T result;

    public static <T> ApiResponse<T> ok(T result) {
        return ApiResponse.<T>builder().code(1000).message("Thành công").result(result).build();
    }

    public static <T> ApiResponse<T> ok(String message, T result) {
        return ApiResponse.<T>builder().code(1000).message(message).result(result).build();
    }

    public static ApiResponse<Void> okMessage(String message) {
        return ApiResponse.<Void>builder().code(1000).message(message).build();
    }

    public static <T> ApiResponse<T> error(int code, String message) {
        return ApiResponse.<T>builder().code(code).message(message).build();
    }
}
