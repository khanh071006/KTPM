package com.example.demo.controller;

import com.example.demo.dto.household.ChangeHeadRequest;
import com.example.demo.dto.household.HouseholdResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.HouseholdService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/** Hộ gia đình theo căn hộ: xem thành viên, đổi chủ hộ – chỉ Ban quản trị (/api/admin/**). */
@RestController
@RequestMapping("/api/admin/households/{apartmentNumber}")
@RequiredArgsConstructor
@BlueMoonApi
public class HouseholdController {

    private final HouseholdService householdService;

    @GetMapping
    public HouseholdResponse members(@PathVariable String apartmentNumber) {
        return householdService.members(apartmentNumber);
    }

    @PutMapping("/head")
    public HouseholdResponse changeHead(@PathVariable String apartmentNumber,
                                        @Valid @RequestBody ChangeHeadRequest request) {
        return householdService.changeHead(apartmentNumber, request);
    }
}
