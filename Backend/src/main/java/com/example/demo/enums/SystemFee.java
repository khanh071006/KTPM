package com.example.demo.enums;

/** Đánh dấu các khoản thu hệ thống có quy định riêng (không xóa được, không tạo bằng tay). */
public enum SystemFee {
    /** Phí dịch vụ: 2.500 – 16.500 đ/m²/tháng. */
    SERVICE(true),
    /** Phí quản lý: tối thiểu 7.000 đ/m²/tháng. */
    MANAGEMENT(true),
    /** Phí gửi xe (issue #20): tính theo số xe của từng hộ, tạo hóa đơn ở màn Phương tiện. */
    PARKING(false);

    private final boolean areaBased;

    SystemFee(boolean areaBased) {
        this.areaBased = areaBased;
    }

    /**
     * Phí dịch vụ / phí quản lý tính theo m²: chỉnh đơn giá ở màn cấu hình, tạo hóa đơn bằng nút chung
     * và tự tạo khi căn hộ có cư dân đầu tiên. Các khoản còn lại có màn hình tạo hóa đơn riêng.
     */
    public boolean isAreaBased() {
        return areaBased;
    }
}
