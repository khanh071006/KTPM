package com.example.demo.security;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Ma trận quyền theo vai trò, chạy với chuỗi filter bảo mật thật.
 * Ô "được" chỉ kiểm tra không bị chặn (khác 401/403); ô "không" phải trả đúng 403.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RoleAccessMatrixTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;

    private static final List<String> ROLES = List.of(Roles.ADMIN, Roles.MANAGER, Roles.CASHIER, Roles.PARKING, Roles.USER);

    @BeforeEach
    void createAccounts() {
        for (String role : ROLES) {
            String name = "matrix_" + role.toLowerCase();
            if (userRepository.findByName(name) == null) {
                User u = new User();
                u.setName(name);
                u.setPassword("x");
                u.setRole(role);
                u.setActivation(true);
                userRepository.save(u);
            }
        }
    }

    private int call(String role, HttpMethod method, String url) throws Exception {
        String token = jwtService.generateToken("matrix_" + role.toLowerCase(), "ROLE_" + role);
        return mockMvc.perform(request(method, url).header("Authorization", "Bearer " + token)
                        .contentType("application/json").content("{}"))
                .andReturn().getResponse().getStatus();
    }

    /** API → các vai trò được phép. */
    private static final Map<String, List<String>> GET_MATRIX = Map.ofEntries(
            Map.entry("/api/admin/users", List.of(Roles.ADMIN, Roles.MANAGER)),
            Map.entry("/api/admin/users/stats", List.of(Roles.ADMIN, Roles.MANAGER)),
            Map.entry("/api/admin/fees", List.of(Roles.MANAGER, Roles.CASHIER)),
            Map.entry("/api/admin/fee-config", List.of(Roles.MANAGER)),
            Map.entry("/api/admin/statistics/overview", List.of(Roles.MANAGER)),
            Map.entry("/api/admin/apartment-list", List.of(Roles.MANAGER)),
            Map.entry("/api/admin/resident-changes", List.of(Roles.MANAGER)),
            Map.entry("/api/admin/payments", List.of(Roles.MANAGER, Roles.CASHIER)),
            Map.entry("/api/admin/unpaid-households", List.of(Roles.MANAGER, Roles.CASHIER)),
            Map.entry("/api/admin/bills", List.of(Roles.MANAGER, Roles.CASHIER)),
            Map.entry("/api/admin/vehicles", List.of(Roles.MANAGER, Roles.PARKING)),
            Map.entry("/api/apartments/list", List.of(Roles.MANAGER, Roles.CASHIER, Roles.PARKING)),
            Map.entry("/admin/home", List.of(Roles.ADMIN, Roles.MANAGER, Roles.CASHIER, Roles.PARKING))
    );

    @Test
    void getEndpointsFollowTheRoleMatrix() throws Exception {
        for (Map.Entry<String, List<String>> e : GET_MATRIX.entrySet()) {
            for (String role : ROLES) {
                int status = call(role, HttpMethod.GET, e.getKey());
                if (e.getValue().contains(role)) {
                    assertNotEquals(403, status, role + " phải vào được GET " + e.getKey());
                    assertNotEquals(401, status, role + " phải vào được GET " + e.getKey());
                } else {
                    assertEquals(403, status, role + " không được vào GET " + e.getKey());
                }
            }
        }
    }

    @Test
    void onlyManagerChangesFeesAndBills() throws Exception {
        for (String role : List.of(Roles.ADMIN, Roles.CASHIER, Roles.PARKING, Roles.USER)) {
            assertEquals(403, call(role, HttpMethod.POST, "/api/admin/fees"), role + " không được tạo khoản thu");
            assertEquals(403, call(role, HttpMethod.DELETE, "/api/admin/bills/999999"), role + " không được xóa hóa đơn");
            assertEquals(403, call(role, HttpMethod.PUT, "/api/admin/fee-config"), role + " không được sửa đơn giá");
        }
    }

    @Test
    void cashierCanConfirmPaymentButParkingCannot() throws Exception {
        assertNotEquals(403, call(Roles.CASHIER, HttpMethod.POST, "/api/admin/bills/999999/confirm-payment"));
        assertEquals(403, call(Roles.PARKING, HttpMethod.POST, "/api/admin/bills/999999/confirm-payment"));
        assertEquals(403, call(Roles.USER, HttpMethod.POST, "/api/admin/bills/999999/confirm-payment"));
    }

    @Test
    void managerCannotGrantStaffRoles() throws Exception {
        String token = jwtService.generateToken("matrix_manager", "ROLE_MANAGER");
        int status = mockMvc.perform(request(HttpMethod.GET, "/api/admin/users/roles")
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getStatus();
        assertEquals(200, status);
        String body = mockMvc.perform(request(HttpMethod.GET, "/api/admin/users/roles")
                        .header("Authorization", "Bearer " + token))
                .andReturn().getResponse().getContentAsString();
        assertEquals(false, body.contains("CASHIER"), "Ban quản lý chỉ thấy vai trò cư dân");
    }
}
