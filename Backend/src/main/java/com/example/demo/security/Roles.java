package com.example.demo.security;

import java.util.List;
import java.util.Set;

/**
 * Vai trò của tài khoản. Cột {@code users.role} lưu tên không có tiền tố (ADMIN, MANAGER...),
 * Spring Security dùng dạng có tiền tố ROLE_.
 */
public final class Roles {

    private Roles() {
    }

    /** Quản trị hệ thống: chỉ quản lý tài khoản và phân quyền. */
    public static final String ADMIN = "ADMIN";
    /** Ban quản lý tòa nhà: căn hộ, cư dân, khoản thu, hóa đơn, thông báo, thống kê. */
    public static final String MANAGER = "MANAGER";
    /** Thu ngân: thu tiền, xác nhận chuyển khoản, hộ chưa nộp. */
    public static final String CASHIER = "CASHIER";
    /** Quản lý nhà xe: phương tiện, thẻ xe, phí gửi xe. */
    public static final String PARKING = "PARKING";
    /** Cư dân (giữ tên USER như dữ liệu cũ). */
    public static final String USER = "USER";

    public static final String ROLE_ADMIN = "ROLE_" + ADMIN;
    public static final String ROLE_MANAGER = "ROLE_" + MANAGER;
    public static final String ROLE_CASHIER = "ROLE_" + CASHIER;
    public static final String ROLE_PARKING = "ROLE_" + PARKING;
    public static final String ROLE_USER = "ROLE_" + USER;

    /** Thứ tự hiển thị trên giao diện. */
    public static final List<String> ALL = List.of(ADMIN, MANAGER, CASHIER, PARKING, USER);

    /** Các vai trò nhân viên (dùng giao diện quản trị). */
    public static final Set<String> STAFF = Set.of(ADMIN, MANAGER, CASHIER, PARKING);

    public static boolean isValid(String role) {
        return role != null && ALL.contains(role);
    }

    public static String label(String role) {
        if (role == null) {
            return "";
        }
        return switch (role) {
            case ADMIN -> "Quản trị hệ thống";
            case MANAGER -> "Ban quản lý";
            case CASHIER -> "Thu ngân";
            case PARKING -> "Quản lý nhà xe";
            case USER -> "Cư dân";
            default -> role;
        };
    }
}
