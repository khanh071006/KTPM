package com.example.demo.exception;

/** Lỗi nghiệp vụ / dữ liệu không hợp lệ, trả về HTTP 400 kèm thông báo tiếng Việt. */
public class BusinessException extends RuntimeException {
    public BusinessException(String message) {
        super(message);
    }
}
