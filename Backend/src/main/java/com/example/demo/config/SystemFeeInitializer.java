package com.example.demo.config;

import com.example.demo.service.FeeService;
import com.example.demo.service.ParkingBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Khi khởi động, bảo đảm luôn có các khoản thu hệ thống: "Phí dịch vụ", "Phí quản lý" và "Phí gửi xe". */
@Component
@RequiredArgsConstructor
public class SystemFeeInitializer implements CommandLineRunner {

    private final FeeService feeService;
    private final ParkingBillService parkingBillService;

    @Override
    public void run(String... args) {
        feeService.ensureSystemFees();
        parkingBillService.ensureParkingFee();
    }
}
