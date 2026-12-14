package com.example.demo.dto.utility;

import java.util.List;

/** Bảng nhập thu hộ của một kỳ: mỗi căn một dòng, ba ô điện / nước / internet (null = chưa nhập). */
public record UtilityGridResponse(String period, List<Row> rows) {

    public record Row(String apartmentNumber, Cell electricity, Cell water, Cell internet) {
    }

    /** status: UNPAID hoặc PAID; hóa đơn đã nộp thì giao diện khóa ô. */
    public record Cell(Long billId, long amount, String status) {
    }
}
