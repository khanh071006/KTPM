package com.example.demo.controller;

import com.example.demo.dto.bill.BillGenerationRequest;
import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.exception.ConflictException;
import com.example.demo.service.BillGenerationService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.bind.annotation.*;

/** Nút "Tạo hóa đơn cho kỳ này" trên màn hình khoản thu – chỉ Ban quản trị. */
@RestController
@RequestMapping("/api/admin/fees/{feeId}/bills")
@RequiredArgsConstructor
@BlueMoonApi
public class BillGenerationController {

    private final BillGenerationService billGenerationService;

    @PostMapping
    public BillGenerationResponse generate(@PathVariable Long feeId,
                                           @RequestBody(required = false) BillGenerationRequest request) {
        try {
            return billGenerationService.generate(feeId, request == null ? null : request.getPeriod());
        } catch (DataIntegrityViolationException e) {
            // Hai người bấm "Tạo hóa đơn" cùng lúc: khóa UNIQUE chặn bản thứ hai, toàn bộ lần tạo đó được hủy
            throw new ConflictException("Hóa đơn kỳ này vừa được tạo bởi thao tác khác, vui lòng tải lại để xem kết quả");
        }
    }
}
