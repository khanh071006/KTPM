package com.example.demo.controller;

import com.example.demo.dto.household.HouseholdSummary;
import com.example.demo.entity.Apartment;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.ApartmentType;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.HouseholdService;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Vehicle;
import com.example.demo.enums.BillStatus;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.VehicleRepository;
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
    private HouseholdService householdService;
    @Autowired
    private VehicleRepository vehicleRepository;
    @Autowired
    private BillRepository billRepository;

    @GetMapping("/list")
    public List<Map<String, Object>> getAllApartments() {
        return toDtos(apartmentService.getAllApartments());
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

        return toDtos(apartmentService.filterApartments(filterParams));
    }

    /** Kèm chủ hộ và số nhân khẩu của từng căn, tính một lần cho cả danh sách (không truy vấn theo từng cư dân). */
    private List<Map<String, Object>> toDtos(List<Apartment> apartments) {
        Map<String, HouseholdSummary> households = householdService.summaries(
                apartments.stream().map(Apartment::getApartmentNumber).toList());
        // Số xe và tiền còn nợ của từng căn, đếm một lần cho cả danh sách
        Map<String, Long> vehicles = vehicleRepository.findAll().stream()
                .collect(Collectors.groupingBy(Vehicle::getApartmentNumber, Collectors.counting()));
        Map<String, Double> unpaid = billRepository.findByStatus(BillStatus.UNPAID).stream()
                .filter(b -> b.getApartmentNumber() != null)
                .collect(Collectors.groupingBy(Bill::getApartmentNumber,
                        Collectors.summingDouble(b -> b.getAmount() == null ? 0 : b.getAmount())));
        return apartments.stream()
                .map(apartment -> {
                    Map<String, Object> dto = convertToDto(apartment,
                            households.getOrDefault(apartment.getApartmentNumber(), HouseholdSummary.EMPTY));
                    dto.put("vehicleCount", vehicles.getOrDefault(apartment.getApartmentNumber(), 0L));
                    dto.put("unpaidAmount", unpaid.getOrDefault(apartment.getApartmentNumber(), 0.0));
                    return dto;
                })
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





    private Map<String, Object> convertToDto(Apartment apartment, HouseholdSummary household) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("id", apartment.getId());
        dto.put("apartmentNumber", apartment.getApartmentNumber());
        dto.put("roomNumber", apartment.getRoomNumber());
        dto.put("floor", apartment.getFloor());
        dto.put("area", apartment.getArea());
        dto.put("status", apartment.getStatus() == null ? null : apartment.getStatus().name());
        dto.put("type", apartment.getType() == null ? null : apartment.getType().name());
        dto.put("ownerName", apartment.getOwnerName());
        dto.put("ownerPhone", apartment.getOwnerPhone());
        dto.put("headId", household.headId());
        dto.put("headName", household.headName());
        dto.put("memberCount", household.memberCount());
        dto.put("residentName", String.join(", ", household.memberNames()));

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
    @PreAuthorize("hasAuthority('ROLE_MANAGER')")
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
