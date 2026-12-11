package com.example.demo.controller;

import com.example.demo.dto.ResidentChangeRequest;
import com.example.demo.dto.ResidentChangeResponse;
import com.example.demo.enums.ResidentChangeType;
import com.example.demo.service.ResidentChangeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin/resident-changes")
public class ResidentChangeController {

    @Autowired
    private ResidentChangeService residentChangeService;

    @PostMapping
    public ResponseEntity<?> create(@Valid @RequestBody ResidentChangeRequest request, Authentication authentication) {
        try {
            String createdBy = (authentication != null) ? authentication.getName() : "admin";
            ResidentChangeResponse created = residentChangeService.create(request, createdBy);
            return ResponseEntity.ok(created);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
        }
    }

    @GetMapping
    public ResponseEntity<List<ResidentChangeResponse>> list(
            @RequestParam(required = false) Long residentId,
            @RequestParam(required = false) String apartmentNumber,
            @RequestParam(required = false) ResidentChangeType changeType) {
        return ResponseEntity.ok(residentChangeService.getHistory(residentId, apartmentNumber, changeType));
    }

    @GetMapping("/resident/{residentId}")
    public ResponseEntity<List<ResidentChangeResponse>> byResident(@PathVariable Long residentId) {
        return ResponseEntity.ok(residentChangeService.getHistory(residentId, null, null));
    }

    @GetMapping("/apartment/{apartmentNumber}")
    public ResponseEntity<List<ResidentChangeResponse>> byApartment(@PathVariable String apartmentNumber) {
        return ResponseEntity.ok(residentChangeService.getHistory(null, apartmentNumber, null));
    }
}