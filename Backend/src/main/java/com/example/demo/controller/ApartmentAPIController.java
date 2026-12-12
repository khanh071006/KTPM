package com.example.demo.controller;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.ApartmentType;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.ResidentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/apartments")
public class ApartmentAPIController {

    @Autowired
    private ApartmentService apartmentService;
    @Autowired
    private ResidentService residentService;

    @GetMapping("/list")
    public List<Map<String, Object>> getAllApartments() {
        List<Apartment> apartments = apartmentService.getAllApartments();
        return apartments.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @GetMapping("/filter")
    public List<Map<String, Object>> filterApartments(
            @RequestParam(value = "apartmentNumber", required = false) String apartmentNumber,
            @RequestParam(value = "roomNumber", required = false) String roomNumber,
            @RequestParam(value = "floors", required = false) String floor,
            @RequestParam(value = "minArea", required = false) Double minArea,
            @RequestParam(value = "maxArea", required = false) Double maxArea,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "type", required = false) String type,
            @RequestParam(value = "filterLogic", defaultValue = "AND") String filterLogic) {

        Map<String, Object> filterParams = buildFilterParams(
                apartmentNumber, roomNumber, floor, minArea, maxArea, status, type, filterLogic);

        List<Apartment> apartments = apartmentService.filterApartments(filterParams);

        return apartments.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private Map<String, Object> buildFilterParams(
            String apartmentNumber, String roomNumber, String floor,
            Double minArea, Double maxArea, String status, String type, String filterLogic) {
        Map<String, Object> filterParams = new HashMap<>();
        if (apartmentNumber != null && !apartmentNumber.isEmpty()) {
            filterParams.put("apartmentNumber", apartmentNumber);
        }
        if (roomNumber != null && !roomNumber.isEmpty()) {
            filterParams.put("roomNumber", roomNumber);
        }
        if (floor != null && !floor.isEmpty()) {
            filterParams.put("floors", parseMultipleValues(floor));
        }
        if (minArea != null) {
            filterParams.put("minArea", minArea);
        }
        if (maxArea != null) {
            filterParams.put("maxArea", maxArea);
        }
        if (status != null && !status.isEmpty()) {
            List<ApartmentStatus> statusList = parseEnumValues(status, ApartmentStatus.class);
            if (!statusList.isEmpty()) {
                filterParams.put("status", statusList);
            }
        }
        if (type != null && !type.isEmpty()) {
            filterParams.put("type", parseEnumValues(type, ApartmentType.class));
        }
        filterParams.put("filterLogic", filterLogic);
        return filterParams;
    }

    private <E extends Enum<E>> List<E> parseEnumValues(String values, Class<E> enumClass) {
        if (values == null || values.isEmpty()) {
            return new ArrayList<>();
        }
        return Arrays.stream(values.split("\\|"))
                .filter(s -> !s.isEmpty())
                .map(s -> {
                    try {
                        return Enum.valueOf(enumClass, s.trim());
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(value -> value != null)
                .collect(Collectors.toList());
    }

    private List<Integer> parseMultipleValues(String values) {
        if (values == null || values.isEmpty()) {
            return new ArrayList<>();
        }

        return Arrays.stream(values.split("\\|"))
                .filter(s -> !s.isEmpty())
                .map(s -> {
                    try {
                        return Integer.parseInt(s.trim());
                    } catch (NumberFormatException e) {
                        return null;
                    }
                })
                .filter(value -> value != null)
                .collect(Collectors.toList());
    }





    private Map<String, Object> convertToDto(Apartment apartment) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("id", apartment.getId());
        dto.put("apartmentNumber", apartment.getApartmentNumber());
        dto.put("roomNumber", apartment.getRoomNumber());
        dto.put("floor", apartment.getFloor());
        dto.put("area", apartment.getArea());
        dto.put("status", apartment.getStatus().name());
        dto.put("type", apartment.getType().name());
        List<String> residentName = new ArrayList<>();
        if (apartment.getResidentIds() != null && !apartment.getResidentIds().isEmpty()) {
            for (Long id : apartment.getResidentIds()) {
                Resident resident = residentService.findById(id);
                if (resident != null) {
                    residentName.add(resident.getFullName());
                }
            }
        }
        String residentNameStr = String.join(", ", residentName);
        dto.put("residentName", residentNameStr);

        return dto;
    }

    @GetMapping("/floors")
    public List<Integer> getAvailableFloors() {
        return apartmentService.getAllApartments().stream()
                .map(Apartment::getFloor)
                .distinct()
                .sorted()
                .collect(Collectors.toList());
    }

    @PostMapping("/batch-update-status")
    @PreAuthorize("hasAuthority('ROLE_ADMIN')")
    public ResponseEntity<?> batchUpdateStatus(@RequestBody Map<String, Object> request) {
        try {
            @SuppressWarnings("unchecked")
            List<Long> ids = (List<Long>) request.get("ids");
            String status = (String) request.get("status");

            if (ids == null || ids.isEmpty()) {
                return ResponseEntity.badRequest().body("Danh sách ID căn hộ không được trống");
            }

            if (status == null || status.isEmpty()) {
                return ResponseEntity.badRequest().body("Trạng thái không được trống");
            }

            ApartmentStatus apartmentStatus;
            try {
                apartmentStatus = ApartmentStatus.valueOf(status);
            } catch (IllegalArgumentException e) {
                return ResponseEntity.badRequest().body("Trạng thái không hợp lệ");
            }

            List<Apartment> apartments = apartmentService.findAllById(ids);
            for (Apartment apartment : apartments) {
                apartment.setStatus(apartmentStatus);
            }

            apartmentService.save(apartments);

            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "Đã cập nhật trạng thái cho " + apartments.size() + " căn hộ",
                "updatedCount", apartments.size()
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Lỗi khi cập nhật trạng thái: " + e.getMessage());
        }
    }
} 
