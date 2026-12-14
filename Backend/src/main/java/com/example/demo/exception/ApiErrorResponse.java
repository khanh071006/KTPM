package com.example.demo.exception;

import java.util.Map;

/**
 * Định dạng lỗi trả về cho frontend.
 *
 * @param message thông báo chung (tiếng Việt)
 * @param errors  lỗi theo từng trường của form (có thể rỗng)
 */
public record ApiErrorResponse(String message, Map<String, String> errors) {
    public static ApiErrorResponse of(String message) {
        return new ApiErrorResponse(message, Map.of());
    }
}
