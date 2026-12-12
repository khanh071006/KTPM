package com.example.demo.enums;

/** Loại phương tiện gửi tại chung cư (issue #20). */
public enum VehicleType {
    XE_MAY("Xe máy"),
    O_TO("Ô tô");

    private final String label;

    VehicleType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
