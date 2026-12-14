package com.example.demo.dto.payment;

import java.time.LocalDate;

/** Hóa đơn chưa nộp, để màn hình thu phí chọn sau khi chọn khoản thu và hộ. */
public record UnpaidBillResponse(
        Long billId,
        Long feeId,
        String feeName,
        String apartmentNumber,
        String billingPeriod,
        Double amount,
        LocalDate dueDate,
        String description,
        boolean transferPending) {
}
