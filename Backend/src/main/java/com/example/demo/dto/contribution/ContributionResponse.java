package com.example.demo.dto.contribution;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Một lần hộ đóng góp. */
public record ContributionResponse(
        Long id,
        Long feeId,
        String feeName,
        String apartmentNumber,
        String payerName,
        Double amount,
        LocalDate paidDate,
        String collectedBy,
        String note,
        LocalDateTime createdAt) {
}
