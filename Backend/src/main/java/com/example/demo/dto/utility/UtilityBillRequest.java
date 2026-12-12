package com.example.demo.dto.utility;

import com.example.demo.enums.UtilityType;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;

/** Lưu số tiền thu hộ của một kỳ. Từng dòng được kiểm tra riêng ở UtilityBillService (dòng lỗi không chặn dòng khác). */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UtilityBillRequest {

    /** yyyy-MM, bỏ trống thì lấy tháng hiện tại. */
    private String period;

    private List<Item> items;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class Item {
        private String apartmentNumber;
        private UtilityType type;
        /** BigDecimal để báo lỗi từng dòng khi nhập số lẻ, thay vì lỗi cả yêu cầu. */
        private BigDecimal amount;
    }
}
