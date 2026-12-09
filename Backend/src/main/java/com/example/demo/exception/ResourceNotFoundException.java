package com.example.demo.exception;

/** Không tìm thấy bản ghi, trả về HTTP 404. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
