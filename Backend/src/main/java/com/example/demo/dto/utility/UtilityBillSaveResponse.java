package com.example.demo.dto.utility;

import com.example.demo.enums.UtilityType;

import java.util.List;

/**
 * Kết quả lưu số tiền thu hộ.
 *
 * @param totalAmount tổng tiền của các hóa đơn vừa tạo hoặc cập nhật
 * @param errors      dòng lỗi; row đếm từ 1 theo thứ tự items (nhập Excel thì là số dòng trong file)
 */
public record UtilityBillSaveResponse(
        String period,
        int created,
        int updated,
        int unchanged,
        long totalAmount,
        List<RowError> errors,
        String message) {

    public record RowError(int row, String apartmentNumber, UtilityType type, String message) {
    }
}
