package com.example.demo.controller;

import com.example.demo.exception.BlueMoonApi;
import com.example.demo.entity.Bill;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BillRepository;
import com.example.demo.service.ResidentAccessService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * Thanh toán của cư dân: xem thông tin chuyển khoản (mã VietQR) và báo đã chuyển khoản.
 * Hóa đơn chỉ thành "Đã nộp" khi thu ngân xác nhận (xem CashierController).
 */
@RestController
@BlueMoonApi
@RequestMapping("/api/user/bills")
public class UserBillController {

    private final BillRepository billRepository;
    private final ResidentAccessService access;

    @Value("${app.payment.bank-id:}")
    private String bankId = "";
    @Value("${app.payment.account-no:}")
    private String accountNo = "";
    @Value("${app.payment.account-name:}")
    private String accountName = "";

    public UserBillController(BillRepository billRepository, ResidentAccessService access) {
        this.billRepository = billRepository;
        this.access = access;
    }

    private Bill ownBill(Long id, Principal principal, boolean forUpdate) {
        Bill bill = (forUpdate ? billRepository.findByIdForUpdate(id) : billRepository.findById(id))
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn"));
        if (principal == null || !access.belongsTo(principal.getName(), bill.getApartmentNumber())) {
            // Không tiết lộ hóa đơn của hộ khác
            throw new ResourceNotFoundException("Không tìm thấy hóa đơn");
        }
        return bill;
    }

    /** Nội dung chuyển khoản cố định theo mã hóa đơn, để thu ngân đối chiếu sao kê. */
    static String transferContent(Bill bill) {
        return "BLUEMOON HD" + bill.getId() + " " + bill.getApartmentNumber();
    }

    private boolean bankConfigured() {
        return !bankId.isBlank() && !accountNo.isBlank();
    }

    @GetMapping("/{id}/payment-info")
    public Map<String, Object> paymentInfo(@PathVariable Long id, Principal principal) {
        Bill bill = ownBill(id, principal, false);
        long amount = Math.round(bill.getAmount() == null ? 0 : bill.getAmount());
        String content = transferContent(bill);

        Map<String, Object> body = new HashMap<>();
        body.put("billId", bill.getId());
        body.put("apartmentNumber", bill.getApartmentNumber());
        body.put("amount", amount);
        body.put("content", content);
        body.put("status", bill.getStatus().name());
        body.put("transferPending", bill.isTransferPending());
        body.put("transferReportedAt", bill.getTransferReportedAt());
        body.put("transferRejectReason", bill.getTransferRejectReason());
        boolean configured = bankConfigured();
        body.put("bankConfigured", configured);
        if (configured) {
            body.put("bankId", bankId);
            body.put("accountNo", accountNo);
            body.put("accountName", accountName);
            body.put("qrImageUrl", "https://img.vietqr.io/image/" + bankId + "-" + accountNo + "-compact2.png"
                    + "?amount=" + amount
                    + "&addInfo=" + URLEncoder.encode(content, StandardCharsets.UTF_8)
                    + "&accountName=" + URLEncoder.encode(accountName, StandardCharsets.UTF_8));
        }
        return body;
    }

    @PostMapping("/{id}/report-transfer")
    @Transactional
    public ResponseEntity<Map<String, Object>> reportTransfer(@PathVariable Long id,
                                                              @RequestBody(required = false) Map<String, String> request,
                                                              Principal principal) {
        Bill bill = ownBill(id, principal, true);
        if (bill.isPaid()) {
            throw new BusinessException("Hóa đơn đã được nộp");
        }
        if (bill.isTransferPending()) {
            throw new BusinessException("Bạn đã báo chuyển khoản cho hóa đơn này, đang chờ thu ngân xác nhận");
        }
        if (!bankConfigured()) {
            throw new BusinessException("Chưa cấu hình tài khoản nhận chuyển khoản. Vui lòng nộp tại quầy thu ngân.");
        }
        String note = request == null ? null : request.get("note");
        if (note != null && note.length() > 500) {
            throw new BusinessException("Ghi chú tối đa 500 ký tự");
        }
        bill.setTransferReportedAt(LocalDateTime.now());
        bill.setTransferReportedBy(principal.getName());
        bill.setTransferNote(note == null || note.isBlank() ? null : note.trim());
        bill.setTransferRejectReason(null);
        billRepository.save(bill);
        return ResponseEntity.ok(Map.of("message", "Đã báo chuyển khoản, chờ thu ngân xác nhận", "billId", bill.getId()));
    }
}
