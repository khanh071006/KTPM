package com.example.demo.security;

import com.example.demo.service.JwtService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Chạy với chuỗi filter bảo mật thật: chưa đăng nhập, token hỏng hoặc token không còn hợp lệ phải trả 401
 * (frontend chỉ tự đăng xuất khi gặp 401); token hợp lệ của admin vẫn dùng được.
 */
@SpringBootTest
@AutoConfigureMockMvc
class HomeSecurityEntryPointTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @Test
    void missingTokenIs401() throws Exception {
        mockMvc.perform(get("/api/user/home")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/fees")).andExpect(status().isUnauthorized());
    }

    @Test
    void brokenTokenIs401() throws Exception {
        mockMvc.perform(get("/api/user/home").header("Authorization", "Bearer abc.def.ghi"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenWhoseRoleNoLongerMatchesTheAccountIs401() throws Exception {
        // Tài khoản admin có role ADMIN trong CSDL, token ghi ROLE_USER thì bị từ chối như token không hợp lệ
        String token = jwtService.generateToken("admin", "ROLE_USER");
        mockMvc.perform(get("/api/user/home").header("Authorization", "Bearer " + token))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void validAdminTokenStillWorks() throws Exception {
        // Quản trị hệ thống chỉ quản lý tài khoản: vào được danh sách tài khoản, không vào được khoản thu.
        String token = jwtService.generateToken("admin", "ROLE_ADMIN");
        mockMvc.perform(get("/api/admin/users").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/admin/fees").header("Authorization", "Bearer " + token))
                .andExpect(status().isForbidden());
    }

    @Test
    void sessionCookieAloneDoesNotKeepAdminLoggedIn() throws Exception {
        // Xác thực chỉ dựa vào JWT: phiên (JSESSIONID) của một lần gọi bằng token admin
        // không được dùng lại để gọi API admin khi không gửi token.
        MockHttpSession session = new MockHttpSession();
        String token = jwtService.generateToken("admin", "ROLE_ADMIN");
        mockMvc.perform(get("/api/admin/users").session(session).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/admin/users").session(session))
                .andExpect(status().isUnauthorized());
    }
}
