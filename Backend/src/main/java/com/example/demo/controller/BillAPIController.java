package com.example.demo.controller;

import com.example.demo.entity.Bill;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.repository.BillRepository;
import com.example.demo.service.BillService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Arrays;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/bills")
public class BillAPIController {

//    @Autowired
//    private BillRepository billRepository;
    
    @Autowired
    private BillService billService;

    @GetMapping("/list")
    public List<Map<String, Object>> getAllBills() {
        List<Bill> bills = billService.getAllBills();
        return bills.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @GetMapping("/filter")
    public List<Map<String, Object>> filterBills(
            @RequestParam(value = "apartmentNumber", required = false) String apartmentNumber,
            @RequestParam(value = "description", required = false) String description,
            @RequestParam(value = "minAmount", required = false) Double minAmount,
            @RequestParam(value = "maxAmount", required = false) Double maxAmount,
            @RequestParam(value = "billType", required = false) String billType,
            @RequestParam(value = "fromDueDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDueDate,
            @RequestParam(value = "toDueDate", required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDueDate,
            @RequestParam(value = "status", required = false) String status,
            @RequestParam(value = "floors", required = false) String floors,
            @RequestParam(value = "filterLogic", defaultValue = "AND") String filterLogic) {

        Map<String, Object> filterParams = new HashMap<>();
        
        if (apartmentNumber != null && !apartmentNumber.isEmpty()) {
            filterParams.put("apartmentNumber", apartmentNumber);
        }
        
        if (description != null && !description.isEmpty()) {
            filterParams.put("description", description);
        }
        
        if (minAmount != null) {
            filterParams.put("minAmount", minAmount);
        }
        
        if (maxAmount != null) {
            filterParams.put("maxAmount", maxAmount);
        }
        
        if (billType != null && !billType.isEmpty()) {
            List<BillType> billTypes = parseBillTypeValues(billType);
            if (!billTypes.isEmpty()) {
                filterParams.put("billType", billTypes);
            }
        }
        
        if (fromDueDate != null) {
            filterParams.put("fromDueDate", fromDueDate);
        }
        
        if (toDueDate != null) {
            filterParams.put("toDueDate", toDueDate);
        }
        
        if (status != null && !status.isEmpty()) {
            List<BillStatus> statusList = parseStatusValues(status);
            if (!statusList.isEmpty()) {
                filterParams.put("status", statusList);
            }
        }
        
        if (floors != null && !floors.isEmpty()) {
            List<Integer> floorList = parseFloorValues(floors);
            if (!floorList.isEmpty()) {
                filterParams.put("floors", floorList);
            }
        }
        
        filterParams.put("filterLogic", filterLogic);
        
        List<Bill> bills = billService.filterBills(filterParams);
        
        return bills.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }
    
    private List<BillType> parseBillTypeValues(String billType) {
        if (billType == null || billType.isEmpty()) {
            return new ArrayList<>();
        }
        
        return Arrays.stream(billType.split("\\|"))
                .filter(s -> !s.isEmpty())
                .map(s -> {
                    try {
                        return BillType.valueOf(s.trim());
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(value -> value != null)
                .collect(Collectors.toList());
    }
    
    private List<BillStatus> parseStatusValues(String status) {
        if (status == null || status.isEmpty()) {
            return new ArrayList<>();
        }
        
        return Arrays.stream(status.split("\\|"))
                .filter(s -> !s.isEmpty())
                .map(s -> {
                    try {
                        return BillStatus.valueOf(s.trim());
                    } catch (IllegalArgumentException e) {
                        return null;
                    }
                })
                .filter(value -> value != null)
                .collect(Collectors.toList());
    }

    private List<Integer> parseFloorValues(String floors) {
        if (floors == null || floors.isEmpty()) {
            return new ArrayList<>();
        }
        
        return Arrays.stream(floors.split(","))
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

    /**
     * Đổi trạng thái nhiều hóa đơn cùng lúc (nút trên màn Quản lý hóa đơn). Chỉ áp dụng cho hóa đơn tạo tay:
     * hóa đơn thuộc khoản thu phải nộp qua màn Thu phí để có phiếu thu, thống kê mới khớp.
     */
    @PostMapping("/batch-update-status")
    public ResponseEntity<Map<String, Object>> batchUpdateStatus(@RequestBody Map<String, Object> request, Principal principal) {
        Object rawIds = request.get("ids");
        String status = request.get("status") == null ? null : String.valueOf(request.get("status"));
        if (!(rawIds instanceof List<?> idList) || idList.isEmpty()) {
            return ResponseEntity.badRequest().body(Map.of("message", "Vui lòng chọn ít nhất một hóa đơn"));
        }
        if (!"PAID".equals(status)) {
            return ResponseEntity.badRequest().body(Map.of("message",
                    "Chỉ hỗ trợ đánh dấu Đã nộp. Muốn hủy nộp, hãy hủy phiếu thu ở màn Thu phí"));
        }
        int updated = 0;
        List<String> errors = new ArrayList<>();
        for (Object o : idList) {
            Long id = Long.valueOf(String.valueOf(o));
            try {
                billService.confirmPayment(id, principal == null ? "unknown" : principal.getName(), true);
                updated++;
            } catch (RuntimeException e) {
                errors.add("HĐ " + id + ": " + e.getMessage());
            }
        }
        Map<String, Object> body = new HashMap<>();
        body.put("updated", updated);
        body.put("errors", errors);
        return ResponseEntity.ok(body);
    }

    @PostMapping("/{id}/mark-paid")
    public Map<String, String> markBillAsPaid(@PathVariable Long id, Principal principal) {
        billService.confirmPayment(id, principal.getName(), true);
        return Map.of("status", "success", "message", "Bill marked as paid successfully");
    }
    
    @DeleteMapping("/{id}")
    public Map<String, String> deleteBill(@PathVariable Long id) {
        billService.deleteBill(id);
        return Map.of("status", "success", "message", "Bill deleted successfully");
    }
    
    private Map<String, Object> convertToDto(Bill bill) {
        Map<String, Object> dto = new HashMap<>();
        dto.put("id", bill.getId());
        dto.put("apartmentNumber", bill.getApartmentNumber());
        dto.put("billType", bill.getBillType());
        dto.put("amount", bill.getAmount());
        dto.put("dueDate", bill.getDueDate());
        dto.put("description", bill.getDescription() != null ? bill.getDescription() : "");
        dto.put("status", bill.getStatus().name());
        
        return dto;
    }
    // Lấy chi tiết một hóa đơn theo ID
    @GetMapping("/{id}")
    public ResponseEntity<Bill> getBill(@PathVariable Long id) {
        Bill bill = billService.getBillById(id);
        return bill != null ? ResponseEntity.ok(bill) : ResponseEntity.notFound().build();
    }
    
} 