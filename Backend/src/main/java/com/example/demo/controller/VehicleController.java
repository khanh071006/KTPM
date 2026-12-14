package com.example.demo.controller;

import com.example.demo.dto.bill.BillGenerationRequest;
import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.dto.vehicle.ParkingFeeResponse;
import com.example.demo.dto.vehicle.VehicleRequest;
import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.exception.ConflictException;
import com.example.demo.service.ParkingBillService;
import com.example.demo.service.VehicleService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Issue #20: phương tiện và phí gửi xe – chỉ Ban quản trị (/api/admin/**). */
@RestController
@RequestMapping("/api/admin/vehicles")
@RequiredArgsConstructor
@BlueMoonApi
public class VehicleController {

    private final VehicleService vehicleService;
    private final ParkingBillService parkingBillService;

    @GetMapping
    public List<VehicleResponse> list(@RequestParam(required = false) String apartmentNumber,
                                      @RequestParam(required = false) VehicleType type,
                                      @RequestParam(required = false) String keyword) {
        return vehicleService.search(apartmentNumber, type, keyword);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public VehicleResponse create(@Valid @RequestBody VehicleRequest request) {
        try {
            return vehicleService.create(request);
        } catch (DataIntegrityViolationException e) {
            throw duplicatePlate();
        }
    }

    @PutMapping("/{id}")
    public VehicleResponse update(@PathVariable Long id, @Valid @RequestBody VehicleRequest request) {
        try {
            return vehicleService.update(id, request);
        } catch (DataIntegrityViolationException e) {
            throw duplicatePlate();
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        vehicleService.delete(id);
    }

    @GetMapping("/stats")
    public java.util.Map<String, Object> stats() {
        return vehicleService.stats();
    }

    @GetMapping("/parking-fee")
    public ParkingFeeResponse parkingFee() {
        return parkingBillService.summary();
    }

    @PostMapping("/parking-bills")
    public BillGenerationResponse generateParkingBills(@RequestBody(required = false) BillGenerationRequest request) {
        try {
            return parkingBillService.generate(request == null ? null : request.getPeriod());
        } catch (DataIntegrityViolationException e) {
            // Hai người bấm cùng lúc: khóa UNIQUE (fee, kỳ, căn) chặn bản thứ hai, cả lần tạo đó được hủy
            throw new ConflictException("Hóa đơn phí gửi xe kỳ này vừa được tạo bởi thao tác khác, vui lòng tải lại");
        }
    }

    /** Hai người cùng thêm một biển số: khóa UNIQUE license_plate chặn bản thứ hai. */
    private static ConflictException duplicatePlate() {
        return new ConflictException("Biển số này vừa được đăng ký bởi thao tác khác, vui lòng tải lại");
    }
}
