package com.example.demo.dto.bill;

import java.time.LocalDate;
import java.util.List;

/**
 * Kết quả tạo hóa đơn hàng loạt.
 *
 * @param existingApartments    căn hộ đã có hóa đơn của khoản thu trong kỳ này (bỏ qua, không tạo trùng)
 * @param missingAreaApartments căn hộ chưa có diện tích nên không tính được phí theo m² (bỏ qua)
 */
public record BillGenerationResponse(
        Long feeId,
        String feeName,
        String billingPeriod,
        LocalDate dueDate,
        int createdCount,
        long totalAmount,
        List<String> existingApartments,
        List<String> missingAreaApartments,
        String message) {
}
