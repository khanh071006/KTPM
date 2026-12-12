package com.example.demo.controller;

import com.example.demo.dto.utility.UtilityBillRequest;
import com.example.demo.dto.utility.UtilityBillSaveResponse;
import com.example.demo.dto.utility.UtilityGridResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.exception.ConflictException;
import com.example.demo.service.UtilityBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/** Issue #21: thu hộ điện, nước, internet – chỉ Ban quản trị (/api/admin/**). */
@RestController
@RequestMapping("/api/admin/utility-bills")
@RequiredArgsConstructor
@BlueMoonApi
public class UtilityBillController {

    private final UtilityBillService utilityBillService;

    @GetMapping
    public UtilityGridResponse grid(@RequestParam(required = false) String period) {
        return utilityBillService.grid(period);
    }

    @PostMapping
    public UtilityBillSaveResponse save(@RequestBody UtilityBillRequest request) {
        try {
            return utilityBillService.save(request.getPeriod(), request.getItems());
        } catch (DataIntegrityViolationException e) {
            throw concurrentSave();
        }
    }

    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UtilityBillSaveResponse importExcel(@RequestParam(value = "file", required = false) MultipartFile file,
                                               @RequestParam(required = false) String period) {
        try {
            return utilityBillService.importExcel(file, period);
        } catch (DataIntegrityViolationException e) {
            throw concurrentSave();
        }
    }

    /** Hai người cùng lưu một căn / loại / kỳ: khóa UNIQUE (fee, kỳ, căn) chặn bản thứ hai, cả lần lưu đó được hủy. */
    private static ConflictException concurrentSave() {
        return new ConflictException("Số liệu thu hộ kỳ này vừa được lưu bởi thao tác khác, vui lòng tải lại rồi lưu lại");
    }
}
