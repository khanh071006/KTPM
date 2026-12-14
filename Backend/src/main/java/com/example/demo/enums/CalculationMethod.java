package com.example.demo.enums;

/** Cách tính số tiền của một khoản thu cho mỗi hộ. */
public enum CalculationMethod {
    /** Đơn giá × diện tích căn hộ (đ/m²). */
    PER_M2,
    /** Số tiền cố định cho mỗi hộ. */
    FIXED,
    /** Hộ tự nhập số tiền (chỉ dùng cho khoản tự nguyện). */
    FREE_AMOUNT
}
