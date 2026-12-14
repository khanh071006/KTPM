package com.example.demo.controller;

import com.example.demo.exception.BlueMoonApi;
import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Resident;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.entity.Payment;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.springframework.format.annotation.DateTimeFormat;
import com.example.demo.service.BillService;
import com.example.demo.service.PaymentService;
import com.example.demo.service.ResidentAccessService;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.TreeMap;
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
    private final PaymentRepository paymentRepository;
    private final FeeRepository feeRepository;

    public CashierController(BillRepository billRepository, PaymentService paymentService,
                             BillService billService, ResidentAccessService access,
                             PaymentRepository paymentRepository, FeeRepository feeRepository) {
        this.billRepository = billRepository;
        this.paymentService = paymentService;
        this.billService = billService;
        this.access = access;
        this.paymentRepository = paymentRepository;
        this.feeRepository = feeRepository;
    }

    /**
     * Thu nhanh tại quầy: thu nhiều hóa đơn khoản thu của một căn trong một lần.
     * Tất cả hoặc không: một hóa đơn lỗi thì không ghi phiếu nào.
     */
    @PostMapping("/collect")
    @Transactional
    public Map<String, Object> collect(@RequestBody Map<String, Object> request, Principal principal) {
        String apartment = request.get("apartmentNumber") == null ? null : String.valueOf(request.get("apartmentNumber")).trim();
        String payer = request.get("payerName") == null ? null : String.valueOf(request.get("payerName")).trim();
        String note = request.get("note") == null ? null : String.valueOf(request.get("note")).trim();
        Object rawIds = request.get("billIds");
        if (apartment == null || apartment.isEmpty()) {
            throw new BusinessException("Vui lòng chọn căn hộ");
        }
        if (!(rawIds instanceof List<?> ids) || ids.isEmpty()) {
            throw new BusinessException("Vui lòng chọn ít nhất một hóa đơn");
        }
        if (payer == null || payer.isEmpty()) {
            throw new BusinessException("Vui lòng nhập tên người nộp");
        }
        if (payer.length() > 255) {
            throw new BusinessException("Tên người nộp tối đa 255 ký tự");
        }
        String cashier = principal == null ? "unknown" : principal.getName();
        List<PaymentResponse> receipts = new ArrayList<>();
        double total = 0;
        for (Object o : ids) {
            Long billId = Long.valueOf(String.valueOf(o));
            Bill bill = billRepository.findByIdForUpdate(billId)
                    .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn " + billId));
            if (!apartment.equalsIgnoreCase(bill.getApartmentNumber())) {
                throw new BusinessException("Hóa đơn #" + billId + " không thuộc căn " + apartment);
            }
            PaymentRequest req = new PaymentRequest();
            req.setBillId(billId);
            req.setPayerName(payer);
            req.setAmount(bill.getAmount());
            req.setPaidDate(LocalDate.now());
            req.setNote(note == null || note.isEmpty() ? null : note);
            req.setMethod("CASH");
            PaymentResponse r = paymentService.record(req, cashier);
            receipts.add(r);
            total += r.amount() == null ? 0 : r.amount();
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("apartmentNumber", apartment.toUpperCase());
        body.put("payerName", payer);
        body.put("collectedBy", cashier);
        body.put("total", total);
        body.put("receipts", receipts);
        return body;
    }

    /** Báo cáo thu trong ngày: các phiếu được ghi nhận trong ngày, theo hình thức, người thu và khoản thu. */
    @GetMapping("/daily-report")
    public Map<String, Object> dailyReport(@RequestParam(required = false)
                                           @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {
        LocalDate day = date == null ? LocalDate.now() : date;
        List<Payment> payments = paymentRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(
                day.atStartOfDay(), day.plusDays(1).atStartOfDay());
        Map<Long, String> feeNames = new HashMap<>();
        feeRepository.findAllById(payments.stream().map(Payment::getFeeId).filter(java.util.Objects::nonNull).distinct().toList())
                .forEach(f -> feeNames.put(f.getId(), f.getName()));

        double total = 0, cash = 0, transfer = 0, unknown = 0;
        Map<String, double[]> byCollector = new TreeMap<>();
        Map<String, double[]> byFee = new TreeMap<>();
        List<Map<String, Object>> items = new ArrayList<>();
        for (Payment p : payments) {
            double amount = p.getAmount() == null ? 0 : p.getAmount();
            boolean isTransfer = "TRANSFER".equals(p.getMethod());
            total += amount;
            boolean isCash = "CASH".equals(p.getMethod());
            if (isTransfer) transfer += amount;
            else if (isCash) cash += amount;
            else unknown += amount;
            double[] c = byCollector.computeIfAbsent(p.getCollectedBy(), k -> new double[2]);
            c[0]++;
            c[1] += amount;
            String fee = p.getFeeId() == null ? "Khác" : feeNames.getOrDefault(p.getFeeId(), "Khoản #" + p.getFeeId());
            double[] f = byFee.computeIfAbsent(fee, k -> new double[2]);
            f[0]++;
            f[1] += amount;
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("id", p.getId());
            row.put("time", p.getCreatedAt());
            row.put("apartmentNumber", p.getApartmentNumber());
            row.put("feeName", fee);
            row.put("payerName", p.getPayerName());
            row.put("amount", amount);
            row.put("method", isTransfer ? "TRANSFER" : isCash ? "CASH" : "UNKNOWN");
            row.put("collectedBy", p.getCollectedBy());
            items.add(row);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("date", day);
        body.put("count", payments.size());
        body.put("total", total);
        body.put("cash", cash);
        body.put("unknown", unknown);
        body.put("transfer", transfer);
        body.put("byCollector", group(byCollector, "collectedBy"));
        body.put("byFee", group(byFee, "feeName"));
        body.put("items", items);
        return body;
    }

    private static List<Map<String, Object>> group(Map<String, double[]> map, String key) {
        List<Map<String, Object>> list = new ArrayList<>();
        map.forEach((k, v) -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put(key, k);
            m.put("count", (long) v[0]);
            m.put("total", v[1]);
            list.add(m);
        });
        return list;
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
        Bill bill = billRepository.findByIdForUpdate(billId)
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
            req.setMethod("TRANSFER");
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
