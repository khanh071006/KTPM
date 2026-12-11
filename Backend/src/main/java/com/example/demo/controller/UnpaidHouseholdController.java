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
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/admin/unpaid-households")
public class UnpaidHouseholdController {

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

        List<Bill> bills = billRepository.findFeeBills(BillStatus.UNPAID, feeId, null);

        if (period != null && !period.isBlank()) {
            String target = period.trim();
            bills = bills.stream()
                    .filter(b -> target.equals(b.getBillingPeriod())
                            || (b.getDueDate() != null && YearMonth.from(b.getDueDate()).toString().equals(target)))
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
                    .orElse(residents.isEmpty() ? "Chưa có thông tin" : residents.get(0).getFullName());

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
}