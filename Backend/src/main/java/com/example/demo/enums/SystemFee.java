package com.example.demo.enums;

/** Đánh dấu các khoản thu hệ thống có quy định riêng (không xóa được, không tạo bằng tay). */
public enum SystemFee {
    /** Phí dịch vụ: 2.500 – 16.500 đ/m²/tháng. */
    SERVICE(null),
    /** Phí quản lý: tối thiểu 7.000 đ/m²/tháng. */
    MANAGEMENT(null),
    /** Phí gửi xe (issue #20): tính theo số xe của từng hộ, tạo hóa đơn ở màn Phương tiện. */
    PARKING("phí gửi xe tính theo số xe của từng hộ, hãy tạo ở màn Phương tiện"),
    /** Thu hộ tiền điện (issue #21): số tiền mỗi căn do Ban quản trị nhập theo hóa đơn nhà cung cấp. */
    ELECTRICITY(SystemFee.UTILITY_HINT),
    /** Thu hộ tiền nước (issue #21). */
    WATER(SystemFee.UTILITY_HINT),
    /** Thu hộ internet (issue #21). */
    INTERNET(SystemFee.UTILITY_HINT);

    private static final String UTILITY_HINT = "số tiền mỗi căn khác nhau, hãy nhập ở màn Thu hộ điện, nước, internet";

    /** Nơi tạo hóa đơn của khoản có màn hình riêng; null với phí dịch vụ / phí quản lý. */
    private final String ownScreenHint;

    SystemFee(String ownScreenHint) {
        this.ownScreenHint = ownScreenHint;
    }

    /**
     * Phí dịch vụ / phí quản lý tính theo m²: chỉnh đơn giá ở màn cấu hình, tạo hóa đơn bằng nút chung
     * và tự tạo khi căn hộ có cư dân đầu tiên. Các khoản còn lại có màn hình tạo hóa đơn riêng.
     */
    public boolean isAreaBased() {
        return ownScreenHint == null;
    }

    /** Lý do không tạo hóa đơn bằng nút chung và nơi tạo đúng. */
    public String getOwnScreenHint() {
        return ownScreenHint;
    }
}
