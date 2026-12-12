package com.example.demo.enums;

public enum BillType {
    FIXED_COST, SERVICE_COST, CONTRIBUTION, ELECTRICITY, WATER, OTHER,
    /** Phí gửi xe (issue #20). Cột MySQL được nâng cấp bởi EnumColumnMigration. */
    PARKING
}
