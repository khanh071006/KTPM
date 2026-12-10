package com.example.demo.service;

import java.text.NumberFormat;
import java.util.Locale;

/** Quy định về đơn giá theo đề bài BlueMoon (đ/m²/tháng). Đặt tên hằng số thay cho số gán cứng. */
public final class FeeRules {

    public static final long SERVICE_FEE_MIN = 2_500L;
    public static final long SERVICE_FEE_MAX = 16_500L;
    public static final long MANAGEMENT_FEE_MIN = 7_000L;

    /** Đơn giá mặc định khi khởi tạo hai khoản thu hệ thống lần đầu. */
    public static final long DEFAULT_SERVICE_FEE = 10_000L;
    public static final long DEFAULT_MANAGEMENT_FEE = 7_000L;
    public static final int DEFAULT_DUE_DAY = 10;

    private FeeRules() {
    }

    /** Định dạng tiền kiểu Việt Nam: 16500 → "16.500". */
    public static String money(long value) {
        return NumberFormat.getInstance(Locale.forLanguageTag("vi-VN")).format(value);
    }

    public static boolean isValidServiceFee(Long price) {
        return price != null && price >= SERVICE_FEE_MIN && price <= SERVICE_FEE_MAX;
    }

    public static boolean isValidManagementFee(Long price) {
        return price != null && price >= MANAGEMENT_FEE_MIN;
    }
}
