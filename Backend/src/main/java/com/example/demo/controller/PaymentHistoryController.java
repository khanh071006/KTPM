package com.example.demo.controller;

import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.PaymentHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Tab "Lịch sử nộp tiền" trong trang chi tiết căn hộ – chỉ Ban quản trị. */
@RestController
@RequestMapping("/api/admin/apartments/{apartmentNumber}/payment-history")
@RequiredArgsConstructor
@BlueMoonApi
public class PaymentHistoryController {

    private final PaymentHistoryService paymentHistoryService;

    @GetMapping
    public ApartmentPaymentHistoryResponse history(@PathVariable String apartmentNumber) {
        return paymentHistoryService.history(apartmentNumber);
    }
}
