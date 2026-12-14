package com.example.demo.controller;

import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.dto.payment.UnpaidBillResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.exception.ConflictException;
import com.example.demo.service.PaymentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/** Ghi nhận thu phí (hộ nộp tiền) – chỉ Ban quản trị. */
@RestController
@RequestMapping("/api/admin/payments")
@RequiredArgsConstructor
@BlueMoonApi
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    public List<PaymentResponse> list(@RequestParam(required = false) Long feeId,
                                      @RequestParam(required = false) String apartmentNumber,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return paymentService.search(feeId, apartmentNumber, fromDate, toDate);
    }

    @GetMapping("/unpaid-bills")
    public List<UnpaidBillResponse> unpaidBills(@RequestParam(required = false) Long feeId,
                                                @RequestParam(required = false) String apartmentNumber) {
        return paymentService.unpaidBills(feeId, apartmentNumber);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PaymentResponse record(@Valid @RequestBody PaymentRequest request, Principal principal) {
        try {
            return paymentService.record(request, principal == null ? "unknown" : principal.getName());
        } catch (DataIntegrityViolationException e) {
            // Hai người cùng ghi nhận một hóa đơn: khóa UNIQUE bill_id chặn bản thứ hai
            throw new ConflictException("Hóa đơn này vừa được ghi nhận nộp bởi thao tác khác, vui lòng tải lại");
        }
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        paymentService.cancel(id);
    }
}
