package com.example.demo.config;

import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class AdminUserInitializer implements CommandLineRunner {

    @Autowired
    private ResidentRepository residentRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        if (!userRepository.existsByName("admin")) {
            Resident adminResident = new Resident();
            adminResident.setFullName("Admin User");
            adminResident.setPhone("0123456789");
            adminResident.setEmail("admin@gmail.com");
            residentRepository.save(adminResident);

            User adminUser = new User();
            adminUser.setResidentId(adminResident.getId());
            adminUser.setName("admin");
            adminUser.setPassword(passwordEncoder.encode("1234567890"));
            adminUser.setRole("ADMIN");
            adminUser.setActivation(true);
            adminUser.setDateCreated("26/03/2025");
            userRepository.save(adminUser);

            System.out.println("Admin user created successfully!");
        }
        createDemoStaffAccounts();
    }

    /**
     * Tạo sẵn tài khoản nhân viên để demo phân quyền. Chỉ chạy khi có biến môi trường DEMO_STAFF_PASSWORD,
     * để mật khẩu không nằm trong mã nguồn. Tài khoản đã có thì bỏ qua.
     */
    private void createDemoStaffAccounts() {
        String password = System.getenv("DEMO_STAFF_PASSWORD");
        if (password == null || password.isBlank()) {
            return;
        }
        String[][] accounts = {
                {"quanly", com.example.demo.security.Roles.MANAGER, "Ban quản lý (demo)"},
                {"thungan", com.example.demo.security.Roles.CASHIER, "Thu ngân (demo)"},
                {"nhaxe", com.example.demo.security.Roles.PARKING, "Quản lý nhà xe (demo)"},
        };
        for (String[] a : accounts) {
            if (userRepository.existsByName(a[0])) {
                continue;
            }
            Resident staff = new Resident();
            staff.setFullName(a[2]);
            // Cột email bắt buộc và duy nhất; tên miền .test không bao giờ gửi thư thật
            staff.setEmail(a[0] + "@bluemoon.test");
            residentRepository.save(staff);

            User user = new User();
            user.setResidentId(staff.getId());
            user.setName(a[0]);
            user.setPassword(passwordEncoder.encode(password));
            user.setRole(a[1]);
            user.setActivation(true);
            userRepository.save(user);
            System.out.println("Demo staff account created: " + a[0] + " (" + a[1] + ")");
        }
    }
}
