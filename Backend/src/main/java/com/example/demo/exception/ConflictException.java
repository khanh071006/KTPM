package com.example.demo.exception;

/** Xung đột dữ liệu có thông báo riêng cho người dùng (HTTP 409). */
public class ConflictException extends RuntimeException {

    public ConflictException(String message) {
        super(message);
    }
}
