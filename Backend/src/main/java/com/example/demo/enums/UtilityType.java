package com.example.demo.enums;

/** Ba khoản thu hộ của issue #21: mỗi loại là một khoản thu hệ thống riêng và một loại hóa đơn. */
public enum UtilityType {
    ELECTRICITY("Tiền điện", "Tiền điện (thu hộ)", SystemFee.ELECTRICITY, BillType.ELECTRICITY),
    WATER("Tiền nước", "Tiền nước (thu hộ)", SystemFee.WATER, BillType.WATER),
    INTERNET("Internet", "Internet (thu hộ)", SystemFee.INTERNET, BillType.INTERNET);

    private final String label;
    private final String feeName;
    private final SystemFee systemFee;
    private final BillType billType;

    UtilityType(String label, String feeName, SystemFee systemFee, BillType billType) {
        this.label = label;
        this.feeName = feeName;
        this.systemFee = systemFee;
        this.billType = billType;
    }

    public String getLabel() {
        return label;
    }

    public String getFeeName() {
        return feeName;
    }

    public SystemFee getSystemFee() {
        return systemFee;
    }

    public BillType getBillType() {
        return billType;
    }
}
