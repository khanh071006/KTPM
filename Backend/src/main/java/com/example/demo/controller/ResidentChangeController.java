package com.example.demo.controller;

import com.example.demo.dto.ResidentChangeRequest;
import com.example.demo.dto.ResidentChangeResponse;
import com.example.demo.enums.ResidentChangeType;
import com.example.demo.service.ResidentChangeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/resident-changes")
public class ResidentChangeController {

    @Autowired
    private ResidentChangeService residentChangeService;

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody ResidentChangeRequest request, Authentication authentication) {
        String createdBy = (authentication != null) ? authentication.getName() : "admin";
        ResidentChangeResponse created = residentChangeService.create(request, createdBy);
        return ResponseEntity.ok(created);
    }

    @GetMapping
    public ResponseEntity<List<ResidentChangeResponse>> list(
            @RequestParam(required = false) Long residentId,
            @RequestParam(required = false) String apartmentNumber,
            @RequestParam(required = false) ResidentChangeType changeType) {
        return ResponseEntity.ok(residentChangeService.getHistory(residentId, apartmentNumber, changeType));
    }

    @GetMapping("/resident/{residentId}")
    public ResponseEntity<List<ResidentChangeResponse>> byResident(@PathVariable Long residentId) {
        return ResponseEntity.ok(residentChangeService.getHistory(residentId, null, null));
    }

    @GetMapping("/apartment/{apartmentNumber}")
    public ResponseEntity<List<ResidentChangeResponse>> byApartment(@PathVariable String apartmentNumber) {
        return ResponseEntity.ok(residentChangeService.getHistory(null, apartmentNumber, null));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<?> handleValidation(MethodArgumentNotValidException ex) {
        String msg = ex.getBindingResult().getFieldErrors().stream()
                .map(err -> err.getDefaultMessage())
                .findFirst()
                .orElse("Dữ liệu không hợp lệ.");
        return ResponseEntity.badRequest().body(Map.of("message", msg));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<?> handleUnreadable(HttpMessageNotReadableException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "message", "Dữ liệu không hợp lệ (kiểm tra lại loại biến đổi: MOVE_IN, MOVE_OUT, TEMPORARY_RESIDENCE, TEMPORARY_ABSENCE và định dạng ngày yyyy-MM-dd)."
        ));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(Map.of(
                "message", "Tham số '" + ex.getName() + "' không hợp lệ."
        ));
    }
}