package com.example.demo.config;

import com.example.demo.service.FeeService;
import com.example.demo.service.ParkingBillService;
import com.example.demo.service.UtilityBillService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Khi khởi động, bảo đảm luôn có các khoản thu hệ thống: phí dịch vụ, phí quản lý, phí gửi xe và ba khoản thu hộ. */
@Component
@RequiredArgsConstructor
public class SystemFeeInitializer implements CommandLineRunner {

    private final FeeService feeService;
    private final ParkingBillService parkingBillService;
    private final UtilityBillService utilityBillService;

    @Override
    public void run(String... args) {
        feeService.ensureSystemFees();
        parkingBillService.ensureParkingFee();
        utilityBillService.ensureUtilityFees();
    }
}
