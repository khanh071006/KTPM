package com.example.demo.security;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.service.JwtService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

/** Token chỉ có hiệu lực khi tài khoản còn tồn tại, chưa bị khóa và đúng quyền hiện tại trong CSDL. */
@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private UserRepository userRepository;

    private final JwtService jwtService = new JwtService("dGVzdC1rZXktY2h1LWR1bmctY2hvLWp1bml0LTMyLWJ5dGU=", 60_000);

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void activeAccountWithMatchingRoleIsAuthenticated() throws Exception {
        when(userRepository.findByName("p1")).thenReturn(account("p1", "USER", true));

        Authentication auth = runFilter(jwtService.generateToken("p1", "ROLE_USER"));

        assertNotNull(auth);
        assertEquals("p1", auth.getName());
    }

    @Test
    void lockedAccountTokenIsIgnored() throws Exception {
        when(userRepository.findByName("p3")).thenReturn(account("p3", "USER", false));

        assertNull(runFilter(jwtService.generateToken("p3", "ROLE_USER")));
    }

    @Test
    void deletedAccountTokenIsIgnored() throws Exception {
        when(userRepository.findByName("hacker")).thenReturn(null);

        assertNull(runFilter(jwtService.generateToken("hacker", "ROLE_ADMIN")));
    }

    @Test
    void roleInTokenMustMatchCurrentRole() throws Exception {
        when(userRepository.findByName("p1")).thenReturn(account("p1", "USER", true));

        assertNull(runFilter(jwtService.generateToken("p1", "ROLE_ADMIN")));
    }

    @Test
    void tokenFromAnotherKeyIsIgnored() throws Exception {
        String forged = new JwtService("89XwhTIZQTUxRtrWNOd2mcFdhqMIXlCwaL12lW36jnw=", 60_000)
                .generateToken("admin", "ROLE_ADMIN");

        assertNull(runFilter(forged));
    }

    private Authentication runFilter(String token) throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/user/home");
        request.addHeader("Authorization", "Bearer " + token);
        MockFilterChain chain = new MockFilterChain();
        new JwtAuthenticationFilter(jwtService, userRepository).doFilter(request, new MockHttpServletResponse(), chain);
        assertNotNull(chain.getRequest(), "Filter phải luôn cho request đi tiếp");
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private static User account(String name, String role, boolean active) {
        User user = new User();
        user.setName(name);
        user.setRole(role);
        user.setActivation(active);
        return user;
    }
}
