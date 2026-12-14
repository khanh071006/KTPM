package com.example.demo.security;

import java.util.List;

import jakarta.servlet.DispatcherType;

import org.springframework.context.annotation.Bean;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
@Configuration
@EnableWebSecurity
public class HomeSecurity {

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
            .csrf(csrf -> csrf.disable())
            // Xác thực chỉ dựa vào JWT gửi kèm mỗi request; không lưu đăng nhập vào HttpSession.
            // Nếu lưu, cookie JSESSIONID của admin sẽ ghi đè token của người khác trên cùng trình duyệt.
            // Đăng ký OTP và gửi thông báo hàng loạt vẫn dùng HttpSession cho dữ liệu riêng, không bị ảnh hưởng.
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                // Lượt chuyển tiếp nội bộ tới /error (403, 404, 405...) không mang JWT; cho qua để giữ đúng mã lỗi gốc,
                // nếu không mọi lỗi sẽ thành 401 và frontend tự đăng xuất người dùng.
                .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                .requestMatchers("/api/auth/**").permitAll()
                .requestMatchers("/api/webhook/sepay").permitAll()
                // Phân quyền theo vai trò (xem Roles). Quy tắc khớp đầu tiên được áp dụng, nên quy tắc hẹp đặt trước.
                // Tài khoản và hồ sơ cư dân: quản trị hệ thống và Ban quản lý.
                .requestMatchers("/api/admin/users/**", "/api/residents/**")
                    .hasAnyAuthority(Roles.ROLE_ADMIN, Roles.ROLE_MANAGER)
                // Thu tiền: Ban quản lý và thu ngân.
                .requestMatchers("/api/admin/payments/**", "/api/admin/unpaid-households/**",
                        "/api/admin/apartments/*/payment-history", "/api/admin/cashier/**")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_CASHIER)
                .requestMatchers(HttpMethod.POST, "/api/admin/bills/*/confirm-payment", "/api/bills/*/mark-paid")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_CASHIER)
                .requestMatchers(HttpMethod.GET, "/api/admin/bills/**", "/api/bills/**")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_CASHIER)
                // Danh sách khoản thu (chỉ xem) để thu ngân chọn khoản khi thu phí.
                .requestMatchers(HttpMethod.GET, "/api/admin/fees")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_CASHIER)
                // Nhà xe: Ban quản lý và quản lý nhà xe.
                .requestMatchers("/api/admin/vehicles/**")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_PARKING)
                // Danh sách căn hộ để tra cứu: mọi nhân viên nghiệp vụ.
                .requestMatchers(HttpMethod.GET, "/api/apartments/**")
                    .hasAnyAuthority(Roles.ROLE_MANAGER, Roles.ROLE_CASHIER, Roles.ROLE_PARKING)
                // Trang cá nhân của nhân viên.
                .requestMatchers("/admin/**")
                    .hasAnyAuthority(Roles.ROLE_ADMIN, Roles.ROLE_MANAGER, Roles.ROLE_CASHIER, Roles.ROLE_PARKING)
                // Còn lại của khu quản lý (căn hộ, khoản thu, hóa đơn, thông báo, thống kê...): Ban quản lý.
                .requestMatchers("/api/admin/**", "/api/apartments/**", "/api/bills/**")
                    .hasAuthority(Roles.ROLE_MANAGER)
                .anyRequest().authenticated()

            )
            // Chưa đăng nhập, token hỏng hoặc hết hạn: trả 401 để frontend xóa token và chuyển về trang đăng nhập.
            // Đã đăng nhập nhưng không đủ quyền vẫn là 403.
            .exceptionHandling(e -> e.authenticationEntryPoint(new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
            .cors(cors -> cors.configurationSource(corsConfigurationSource())); // ✅ Gọi CORS config

        return http.build();
    }
    
    @Bean
    CorsConfigurationSource corsConfigurationSource() { // ✅ Khai báo corsConfigurationSource() ở đây
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(List.of("https://front-end-lyart-eight.vercel.app",
                "http://localhost:3000", "http://192.168.2.4:3000", "http://103.255.238.9")); // ✅ Cho phép React truy cập
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));
        config.setAllowCredentials(true);
        config.setExposedHeaders(List.of("Content-Disposition"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
    
    @Bean
    AuthenticationManager authenticationManager(
            AuthenticationConfiguration authenticationConfiguration) throws Exception {
        return authenticationConfiguration.getAuthenticationManager();
    }
}
