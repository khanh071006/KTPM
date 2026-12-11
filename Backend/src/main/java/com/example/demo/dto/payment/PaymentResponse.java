package com.example.demo.dto.payment;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record PaymentResponse(
        Long id,
        Long feeId,
        String feeName,
        Long billId,
        String billingPeriod,
        String apartmentNumber,
        String payerName,
        Double amount,
        LocalDate paidDate,
        String collectedBy,
        String note,
        LocalDateTime createdAt) {
}
