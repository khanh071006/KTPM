package com.example.demo.service;

import java.text.NumberFormat;
import java.util.Locale;

/** Quy định về đơn giá theo đề bài BlueMoon (đ/m²/tháng). Đặt tên hằng số thay cho số gán cứng. */
public final class FeeRules {

    public static final long SERVICE_FEE_MIN = 2_500L;
    public static final long SERVICE_FEE_MAX = 16_500L;
    public static final long MANAGEMENT_FEE_MIN = 7_000L;

    /**
     * Trần đơn giá khoản thu, chặn nhập nhầm thừa số 0: 1.000.000 đ/m² cho khoản tính theo m²,
     * 100.000.000 đ/hộ cho khoản cố định.
     */
    public static final long UNIT_PRICE_PER_M2_MAX = 1_000_000L;
    public static final long UNIT_PRICE_FIXED_MAX = 100_000_000L;

    /** Đơn giá mặc định khi khởi tạo hai khoản thu hệ thống lần đầu. */
    public static final long DEFAULT_SERVICE_FEE = 10_000L;
    public static final long DEFAULT_MANAGEMENT_FEE = 7_000L;
    public static final int DEFAULT_DUE_DAY = 10;

    /** Kỳ được tạo hóa đơn: từ 3 tháng trước (tạo bù) đến tháng sau (tạo trước) so với tháng hiện tại. */
    public static final int BILLING_MONTHS_BACK = 3;
    public static final int BILLING_MONTHS_AHEAD = 1;

    /** Phí gửi xe theo đề bài (đ/xe/tháng), issue #20. */
    public static final long PARKING_MOTORBIKE_PRICE = 70_000L;
    public static final long PARKING_CAR_PRICE = 1_200_000L;

    /** Số ngày cho hộ nộp khi hóa đơn được tạo mà hạn nộp thường lệ đã qua (hoặc khi cư dân mới chuyển vào). */
    public static final int LATE_BILL_DUE_DAYS = 10;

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
