package com.example.demo.exception;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Gắn lên controller mới của nhóm để lỗi được trả về theo định dạng {@link ApiErrorResponse}
 * (xử lý bởi {@link ApiExceptionHandler}). Controller cũ của template không bị ảnh hưởng.
 */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface BlueMoonApi {
}
