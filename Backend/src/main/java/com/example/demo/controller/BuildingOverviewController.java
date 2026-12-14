package com.example.demo.controller;

import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.BuildingOverviewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/** Tổng quan tòa nhà cho Ban quản lý (quyền theo HomeSecurity: /api/admin/** chỉ Ban quản lý). */
@RestController
@BlueMoonApi
@RequestMapping("/api/admin/building")
public class BuildingOverviewController {

    private final BuildingOverviewService service;

    public BuildingOverviewController(BuildingOverviewService service) {
        this.service = service;
    }

    @GetMapping("/overview")
    public Map<String, Object> overview() {
        return service.overview(LocalDate.now());
    }
}
