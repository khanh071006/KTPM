package com.example.demo.security;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpMethod;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.servlet.mvc.method.RequestMappingInfo;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;

/**
 * Quét MỌI endpoint mà backend khai báo (lấy từ RequestMappingHandlerMapping, nên thêm API mới là tự được kiểm)
 * và gọi thử với từng vai trò, theo ma trận quyền trong de-xuat-chuc-nang-theo-role.md.
 * <ul>
 *   <li>Không gửi token: mọi API không công khai phải trả 401.</li>
 *   <li>Vai trò không có quyền: phải trả 403 (bị chặn trước khi vào controller, nên không có tác dụng phụ).</li>
 *   <li>Vai trò có quyền: với GET, gọi thật và không được trả 401/403. Với POST/PUT/DELETE chỉ kiểm phía bị chặn,
 *       để test không gửi email hay sửa dữ liệu.</li>
 * </ul>
 * Mọi lỗi được gom lại và báo một lần, để thấy hết các chỗ sai.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AllEndpointsRoleTest {

    private static final String A = Roles.ADMIN, M = Roles.MANAGER, C = Roles.CASHIER, P = Roles.PARKING, U = Roles.USER;
    private static final List<String> ALL_ROLES = List.of(A, M, C, P, U);
    private static final Set<String> PUBLIC = Set.of("PUBLIC");

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;
    @Autowired private UserRepository userRepository;
    @Autowired @Qualifier("requestMappingHandlerMapping")
    private RequestMappingHandlerMapping handlerMapping;

    @BeforeEach
    void createAccounts() {
        for (String role : ALL_ROLES) {
            String name = "allep_" + role.toLowerCase();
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

    /** Ma trận quyền mong muốn, viết theo nghiệp vụ (không chép từ HomeSecurity). */
    static Set<String> expectedRoles(String method, String path) {
        if (path.startsWith("/api/auth/") || path.equals("/api/webhook/sepay") || path.startsWith("/error")) {
            return PUBLIC;
        }
        // Tài khoản, hồ sơ cư dân
        if (path.startsWith("/api/admin/users") || path.startsWith("/api/residents")) {
            return Set.of(A, M);
        }
        // Thu tiền
        if (path.startsWith("/api/admin/payments") || path.startsWith("/api/admin/unpaid-households")
                || path.matches("/api/admin/apartments/[^/]+/payment-history.*") || path.startsWith("/api/admin/cashier")) {
            return Set.of(M, C);
        }
        if (method.equals("POST") && (path.matches("/api/admin/bills/[^/]+/confirm-payment")
                || path.matches("/api/bills/[^/]+/mark-paid"))) {
            return Set.of(M, C);
        }
        if (method.equals("GET") && (path.startsWith("/api/admin/bills") || path.startsWith("/api/bills"))) {
            return Set.of(M, C);
        }
        if (method.equals("GET") && path.equals("/api/admin/fees")) {
            return Set.of(M, C);
        }
        // Nhà xe
        if (path.startsWith("/api/admin/vehicles")) {
            return Set.of(M, P);
        }
        // Tra cứu căn hộ
        if (method.equals("GET") && path.startsWith("/api/apartments")) {
            return Set.of(M, C, P);
        }
        // Trang cá nhân nhân viên
        if (path.startsWith("/admin/")) {
            return Set.of(A, M, C, P);
        }
        // Còn lại của khu quản lý
        if (path.startsWith("/api/admin/") || path.startsWith("/api/apartments") || path.startsWith("/api/bills")) {
            return Set.of(M);
        }
        // /api/user/**, /api/notifications/**: mọi tài khoản đã đăng nhập
        return Set.copyOf(ALL_ROLES);
    }

    private static String concrete(String pattern) {
        return pattern
                .replaceAll("\\{apartmentNumber[^}]*}", "A9999")
                .replaceAll("\\{[^}]+}", "999999")
                .replace("/**", "/x");
    }

    private int call(String role, String method, String url) throws Exception {
        var req = request(HttpMethod.valueOf(method), url).contentType("application/json").content("{}");
        if (role != null) {
            req.header("Authorization", "Bearer " + jwtService.generateToken("allep_" + role.toLowerCase(), "ROLE_" + role));
        }
        return mockMvc.perform(req).andReturn().getResponse().getStatus();
    }

    @Test
    void everyEndpointFollowsTheRoleMatrix() throws Exception {
        List<String> problems = new ArrayList<>();
        Set<String> checked = new TreeSet<>();

        for (RequestMappingInfo info : handlerMapping.getHandlerMethods().keySet()) {
            Set<RequestMethod> methods = info.getMethodsCondition().getMethods();
            if (methods.isEmpty()) {
                methods = Set.of(RequestMethod.GET);
            }
            for (String pattern : info.getPatternValues()) {
                for (RequestMethod rm : methods) {
                    String method = rm.name();
                    String url = concrete(pattern);
                    Set<String> allowed = expectedRoles(method, pattern);
                    if (allowed == PUBLIC) {
                        continue;
                    }
                    checked.add(method + " " + pattern);

                    int anon = call(null, method, url);
                    if (anon != 401) {
                        problems.add(method + " " + pattern + ": không token phải 401, nhận " + anon);
                    }
                    for (String role : ALL_ROLES) {
                        boolean mayRun = method.equals("GET");
                        if (allowed.contains(role)) {
                            if (!mayRun) continue;
                            int s = call(role, method, url);
                            if (s == 401 || s == 403) {
                                problems.add(method + " " + pattern + ": " + role + " phải được vào, nhận " + s);
                            }
                        } else {
                            int s = call(role, method, url);
                            if (s != 403) {
                                problems.add(method + " " + pattern + ": " + role + " phải bị chặn 403, nhận " + s);
                            }
                        }
                    }
                }
            }
        }

        System.out.println("AllEndpointsRoleTest: đã kiểm " + checked.size() + " endpoint × " + ALL_ROLES.size() + " vai trò");
        checked.forEach(e -> System.out.println("  " + e));
        assertTrue(checked.size() > 50, "Quét được quá ít endpoint: " + checked.size());
        assertTrue(problems.isEmpty(), problems.size() + " chỗ sai quyền:\n" + String.join("\n", problems));
    }
}
