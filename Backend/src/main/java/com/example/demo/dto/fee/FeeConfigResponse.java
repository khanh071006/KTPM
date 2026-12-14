package com.example.demo.dto.fee;

/**
 * Đơn giá hiện tại của hai khoản thu hệ thống, kèm giới hạn để giao diện hiển thị gợi ý.
 */
public record FeeConfigResponse(
        Long serviceFeeId,
        Long serviceFeePerM2,
        Long managementFeeId,
        Long managementFeePerM2,
        long serviceFeeMin,
        long serviceFeeMax,
        long managementFeeMin) {
}
