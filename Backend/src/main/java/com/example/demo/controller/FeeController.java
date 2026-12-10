package com.example.demo.controller;

import com.example.demo.dto.fee.FeeRequest;
import com.example.demo.entity.Fee;
import com.example.demo.enums.FeeType;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** REST API quản lý khoản thu – chỉ Ban quản trị (ROLE_ADMIN) được gọi. */
@RestController
@RequestMapping("/api/admin/fees")
@RequiredArgsConstructor
@BlueMoonApi
public class FeeController {

    private final FeeService feeService;

    /** Danh sách khoản thu, tìm theo từ khóa và lọc theo loại / trạng thái. */
    @GetMapping
    public List<Fee> list(@RequestParam(required = false) String keyword,
                          @RequestParam(required = false) FeeType feeType,
                          @RequestParam(required = false) Boolean active) {
        return feeService.search(keyword, feeType, active);
    }

    @GetMapping("/{id}")
    public Fee get(@PathVariable Long id) {
        return feeService.getById(id);
    }

    @PostMapping
    public ResponseEntity<Fee> create(@Valid @RequestBody FeeRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(feeService.create(request));
    }

    @PutMapping("/{id}")
    public Fee update(@PathVariable Long id, @Valid @RequestBody FeeRequest request) {
        return feeService.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        feeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
