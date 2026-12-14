package com.example.demo.controller;

import com.example.demo.dto.UnpaidHouseholdDTO;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Resident;
import com.example.demo.enums.BillStatus;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.ResidentRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/unpaid-households")
public class UnpaidHouseholdController {

    /** Căn hộ không có chủ hộ: không lấy tên thành viên khác thay vào, tránh nhắc nhầm người. */
    static final String NO_HEAD = "Chưa có chủ hộ";

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private ResidentRepository residentRepository;

    @GetMapping
    public ResponseEntity<List<UnpaidHouseholdDTO>> getUnpaidHouseholds(
            @RequestParam(required = false) Long feeId,
            @RequestParam(required = false) String period) {

        String targetPeriod = null;
        if (period != null && !period.isBlank()) {
            targetPeriod = period.trim();
            if (!"ONCE".equalsIgnoreCase(targetPeriod)) {
                if (!targetPeriod.matches("\\d{4}-\\d{2}")) {
                    throw new IllegalArgumentException("Kỳ thu không hợp lệ. Định dạng đúng là yyyy-MM (ví dụ: 2026-12) hoặc ONCE.");
                }
                try {
                    YearMonth.parse(targetPeriod);
                } catch (DateTimeParseException e) {
                    throw new IllegalArgumentException("Tháng trong kỳ thu không hợp lệ (chỉ nhận từ 01 đến 12).");
                }
            } else {
                targetPeriod = "ONCE";
            }
        }

        List<Bill> bills = billRepository.findFeeBills(BillStatus.UNPAID, feeId, null);

        if (targetPeriod != null) {
            String finalTarget = targetPeriod;
            bills = bills.stream()
                    .filter(b -> finalTarget.equals(b.getBillingPeriod()))
                    .toList();
        }

        Map<Long, String> feeNames = feeRepository.findAll().stream()
                .collect(Collectors.toMap(Fee::getId, Fee::getName, (a, b) -> a));

        Map<String, List<Resident>> residentsByApt = new HashMap<>();
        List<UnpaidHouseholdDTO> result = new ArrayList<>();

        for (Bill b : bills) {
            String apt = b.getApartmentNumber();
            List<Resident> residents = residentsByApt.computeIfAbsent(
                    apt, k -> residentRepository.findByApartmentNumber(k));

            List<Long> residentIds = residents.stream()
                    .map(Resident::getId)
                    .toList();

            String headName = residents.stream()
                    .filter(r -> r.isHouseholdHead()
                            || "chủ hộ".equalsIgnoreCase(
                            r.getRelationshipToHead() != null ? r.getRelationshipToHead().trim() : ""))
                    .map(Resident::getFullName)
                    .findFirst()
                    .orElse(NO_HEAD);

            result.add(new UnpaidHouseholdDTO(
                    b.getId(),
                    b.getFeeId(),
                    feeNames.getOrDefault(b.getFeeId(), "Khoản thu #" + b.getFeeId()),
                    b.getBillingPeriod(),
                    apt,
                    headName,
                    b.getAmount(),
                    b.getDueDate(),
                    residentIds
            ));
        }

        return ResponseEntity.ok(result);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> handleIllegalArgument(IllegalArgumentException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", ex.getMessage()));
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<?> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return ResponseEntity.badRequest().body(Map.of("message", "Tham số '" + ex.getName() + "' không đúng định dạng số."));
    }
}