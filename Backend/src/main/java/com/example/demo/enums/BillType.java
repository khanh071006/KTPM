package com.example.demo.enums;

/** Loại hóa đơn. Cột MySQL bills.bill_type được bổ sung giá trị mới bởi EnumColumnMigration. */
public enum BillType {
    FIXED_COST, SERVICE_COST, CONTRIBUTION, ELECTRICITY, WATER, OTHER,
    /** Phí gửi xe (issue #20). */
    PARKING,
    /** Thu hộ internet (issue #21). */
    INTERNET
}
