package com.example.demo.controller;

import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.HouseholdSummaryService;
import com.example.demo.service.ResidentAccessService;
import com.example.demo.service.VehicleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;
import java.util.Map;

/** API riêng của cư dân về hộ mình: tổng hợp "Hộ của tôi" và danh sách xe. */
@RestController
@BlueMoonApi
@RequestMapping("/api/user")
public class UserHouseholdController {

    private final VehicleService vehicleService;
    private final ResidentAccessService access;
    private final HouseholdSummaryService householdSummaryService;

    public UserHouseholdController(VehicleService vehicleService, ResidentAccessService access,
                                 HouseholdSummaryService householdSummaryService) {
        this.vehicleService = vehicleService;
        this.access = access;
        this.householdSummaryService = householdSummaryService;
    }

    @GetMapping("/household")
    public Map<String, Object> household(Principal principal) {
        return householdSummaryService.summary(principal == null ? null : principal.getName());
    }

    @GetMapping("/vehicles")
    public List<VehicleResponse> myVehicles(Principal principal) {
        if (principal == null) {
            return List.of();
        }
        return vehicleService.byApartments(access.apartmentNumbersOf(principal.getName()));
    }
}
