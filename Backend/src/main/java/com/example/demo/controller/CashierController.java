package com.example.demo.controller;

import com.example.demo.exception.BlueMoonApi;
import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Resident;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BillRepository;
import com.example.demo.service.BillService;
import com.example.demo.service.PaymentService;
import com.example.demo.service.ResidentAccessService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Nghiệp vụ của thu ngân với chuyển khoản do cư dân báo: xem danh sách chờ, xác nhận hoặc từ chối.
 * Quyền: Ban quản lý và thu ngân (HomeSecurity, /api/admin/cashier/**).
 */
@RestController
@BlueMoonApi
@RequestMapping("/api/admin/cashier")
public class CashierController {

    private final BillRepository billRepository;
    private final PaymentService paymentService;
    private final BillService billService;
    private final ResidentAccessService access;

    public CashierController(BillRepository billRepository, PaymentService paymentService,
                             BillService billService, ResidentAccessService access) {
        this.billRepository = billRepository;
        this.paymentService = paymentService;
        this.billService = billService;
        this.access = access;
    }

    private String reporterName(Bill bill) {
        if (bill.getTransferReportedBy() == null) {
            return null;
        }
        Resident r = access.currentResident(bill.getTransferReportedBy());
        return r != null && r.getFullName() != null ? r.getFullName() : bill.getTransferReportedBy();
    }

    private Map<String, Object> toRow(Bill bill) {
        Map<String, Object> row = new HashMap<>();
        row.put("billId", bill.getId());
        row.put("apartmentNumber", bill.getApartmentNumber());
        row.put("description", bill.getDescription() != null ? bill.getDescription()
                : (bill.getFee() != null ? bill.getFee().getName() : String.valueOf(bill.getBillType())));
        row.put("billingPeriod", bill.getBillingPeriod());
        row.put("amount", bill.getAmount());
        row.put("dueDate", bill.getDueDate());
        row.put("reportedAt", bill.getTransferReportedAt());
        row.put("reportedBy", bill.getTransferReportedBy());
        row.put("reporterName", reporterName(bill));
        row.put("note", bill.getTransferNote());
        row.put("transferContent", UserBillController.transferContent(bill));
        return row;
    }

    @GetMapping("/pending-transfers")
    public List<Map<String, Object>> pendingTransfers() {
        return billRepository.findByStatusAndTransferReportedAtIsNotNullOrderByTransferReportedAtAsc(BillStatus.UNPAID)
                .stream().map(this::toRow).toList();
    }

    private Bill pendingBill(Long billId) {
        Bill bill = billRepository.findById(billId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn"));
        if (!bill.isTransferPending()) {
            throw new BusinessException("Hóa đơn này không có chuyển khoản đang chờ xác nhận");
        }
        return bill;
    }

    /** Xác nhận đã nhận tiền: hóa đơn khoản thu được ghi phiếu thu như thu tại quầy, để thống kê khớp. */
    @PostMapping("/transfers/{billId}/confirm")
    @Transactional
    public Map<String, Object> confirm(@PathVariable Long billId, Principal principal) {
        Bill bill = pendingBill(billId);
        String cashier = principal == null ? "unknown" : principal.getName();
        if (bill.getFeeId() != null) {
            PaymentRequest req = new PaymentRequest();
            req.setBillId(bill.getId());
            String payer = reporterName(bill);
            req.setPayerName(payer == null || payer.isBlank() ? "Cư dân căn " + bill.getApartmentNumber() : payer);
            req.setAmount(bill.getAmount());
            LocalDate paid = bill.getTransferReportedAt().toLocalDate();
            req.setPaidDate(paid.isAfter(LocalDate.now()) ? LocalDate.now() : paid);
            req.setNote("Chuyển khoản" + (bill.getTransferNote() != null ? " – " + bill.getTransferNote() : ""));
            paymentService.record(req, cashier);
        } else {
            billService.confirmPayment(bill.getId(), cashier, true);
        }
        return Map.of("message", "Đã xác nhận chuyển khoản", "billId", billId);
    }

    @PostMapping("/transfers/{billId}/reject")
    @Transactional
    public Map<String, Object> reject(@PathVariable Long billId, @RequestBody(required = false) Map<String, String> request) {
        Bill bill = pendingBill(billId);
        String reason = request == null ? null : request.get("reason");
        if (reason == null || reason.isBlank()) {
            throw new BusinessException("Vui lòng nhập lý do từ chối để cư dân biết");
        }
        bill.setTransferReportedAt(null);
        bill.setTransferRejectReason(reason.trim());
        billRepository.save(bill);
        return Map.of("message", "Đã từ chối chuyển khoản", "billId", billId);
    }
}
