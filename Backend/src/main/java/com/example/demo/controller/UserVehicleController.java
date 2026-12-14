package com.example.demo.controller;

import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.ResidentAccessService;
import com.example.demo.service.VehicleService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.security.Principal;
import java.util.List;

/** Cư dân xem các xe của hộ mình: biển số, số thẻ, khu và vị trí đỗ. */
@RestController
@BlueMoonApi
@RequestMapping("/api/user/vehicles")
public class UserVehicleController {

    private final VehicleService vehicleService;
    private final ResidentAccessService access;

    public UserVehicleController(VehicleService vehicleService, ResidentAccessService access) {
        this.vehicleService = vehicleService;
        this.access = access;
    }

    @GetMapping
    public List<VehicleResponse> myVehicles(Principal principal) {
        if (principal == null) {
            return List.of();
        }
        return vehicleService.byApartments(access.apartmentNumbersOf(principal.getName()));
    }
}
