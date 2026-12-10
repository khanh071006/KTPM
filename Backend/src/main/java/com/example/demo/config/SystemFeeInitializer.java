package com.example.demo.config;

import com.example.demo.service.FeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/** Khi khởi động, bảo đảm luôn có hai khoản thu hệ thống "Phí dịch vụ" và "Phí quản lý". */
@Component
@RequiredArgsConstructor
public class SystemFeeInitializer implements CommandLineRunner {

    private final FeeService feeService;

    @Override
    public void run(String... args) {
        feeService.ensureSystemFees();
    }
}
