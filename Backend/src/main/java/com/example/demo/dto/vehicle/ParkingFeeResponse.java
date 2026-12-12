package com.example.demo.dto.vehicle;

/**
 * Tóm tắt phí gửi xe cho đầu màn hình Phương tiện.
 *
 * @param householdCount số hộ có ít nhất một xe
 * @param expectedTotal  tổng tiền một tháng nếu tạo hóa đơn cho mọi hộ có xe
 */
public record ParkingFeeResponse(
        Long feeId,
        String feeName,
        long motorbikePrice,
        long carPrice,
        long motorbikeCount,
        long carCount,
        long householdCount,
        long expectedTotal) {
}
