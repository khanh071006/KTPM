package com.example.demo.dto.contribution;

import java.time.LocalDate;

/**
 * Một đợt đóng góp (khoản thu tự nguyện) kèm tổng tiền đã góp.
 *
 * @param status UPCOMING (chưa bắt đầu) / ONGOING (đang diễn ra) / ENDED (đã kết thúc) / STOPPED (ngừng áp dụng)
 */
public record ContributionCampaignResponse(
        Long feeId,
        String name,
        String description,
        LocalDate startDate,
        LocalDate endDate,
        boolean active,
        String status,
        String statusLabel,
        long totalAmount,
        long contributionCount,
        long householdCount) {
}
