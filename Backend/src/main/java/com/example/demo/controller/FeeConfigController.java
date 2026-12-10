package com.example.demo.controller;

import com.example.demo.dto.fee.FeeConfigRequest;
import com.example.demo.dto.fee.FeeConfigResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.FeeService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Cấu hình đơn giá phí dịch vụ / phí quản lý – chỉ Ban quản trị. */
@RestController
@RequestMapping("/api/admin/fee-config")
@RequiredArgsConstructor
@BlueMoonApi
public class FeeConfigController {

    private final FeeService feeService;

    @GetMapping
    public FeeConfigResponse get() {
        return feeService.getConfig();
    }

    @PutMapping
    public FeeConfigResponse update(@Valid @RequestBody FeeConfigRequest request) {
        return feeService.updateConfig(request);
    }
}
