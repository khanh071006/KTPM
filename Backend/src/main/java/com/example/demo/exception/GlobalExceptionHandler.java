package com.example.demo.exception;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.http.ResponseEntity;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.AuthenticationException;

@ControllerAdvice
public class GlobalExceptionHandler {

    public static final String INACTIVE_ACCOUNT_MESSAGE =
            "Tài khoản chưa được Ban quản trị kích hoạt hoặc đã bị khóa. Vui lòng liên hệ Ban quản trị.";

    /** Lỗi nghiệp vụ ở các controller cũ: trả 400 kèm thông báo, không phải lỗi máy chủ. */
    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<String> handleBusinessException(BusinessException ex) {
        return new ResponseEntity<>(ex.getMessage(), HttpStatus.BAD_REQUEST);
    }

    /** Body gửi lên không phải JSON hợp lệ: trả 400 thay vì 500. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<String> handleUnreadable(HttpMessageNotReadableException ex) {
        return new ResponseEntity<>("Dữ liệu gửi lên sai định dạng.", HttpStatus.BAD_REQUEST);
    }

    /** Đúng mật khẩu nhưng tài khoản đang chờ Ban quản trị duyệt hoặc đã bị khóa: trả 403 kèm lý do rõ ràng. */
    @ExceptionHandler(DisabledException.class)
    public ResponseEntity<String> handleDisabled(DisabledException ex) {
        return new ResponseEntity<>(INACTIVE_ACCOUNT_MESSAGE, HttpStatus.FORBIDDEN);
    }

    /** Đăng nhập sai tên hoặc sai mật khẩu: trả 401, không phải lỗi máy chủ. */
    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<String> handleAuthenticationException(AuthenticationException ex) {
        return new ResponseEntity<>("Tên đăng nhập hoặc mật khẩu không đúng.", HttpStatus.UNAUTHORIZED);
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<String> handleRuntimeException(RuntimeException ex) {
        return new ResponseEntity<>("Runtime Exception occurred: " + ex.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
    }
}