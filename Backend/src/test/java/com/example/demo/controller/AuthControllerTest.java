package com.example.demo.controller;

import com.example.demo.exception.GlobalExceptionHandler;
import com.example.demo.entity.User;
import com.example.demo.service.JwtService;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Đăng nhập sai trả 401, body hỏng trả 400, không còn 500 "Runtime Exception occurred".
 * Đúng mật khẩu nhưng tài khoản chờ duyệt hoặc bị khóa trả 403 kèm lý do; sai mật khẩu thì không lộ trạng thái.
 */
@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthenticationManager authenticationManager;
    @Mock
    private JwtService jwtService;
    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new AuthController(authenticationManager, jwtService, userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                // Spring Boot trả chuỗi bằng UTF-8; MockMvc standalone mặc định ISO-8859-1 nên đặt lại cho giống
                .setMessageConverters(new StringHttpMessageConverter(StandardCharsets.UTF_8),
                        new MappingJackson2HttpMessageConverter())
                .build();
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"admin\",\"password\":\"sai\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Tên đăng nhập hoặc mật khẩu không đúng."));
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{hong"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Dữ liệu gửi lên sai định dạng."));
    }

    private void passwordAccepted(String name) {
        org.springframework.security.core.userdetails.UserDetails details =
                org.springframework.security.core.userdetails.User.withUsername(name).password("x").roles("USER").build();
        when(authenticationManager.authenticate(any()))
                .thenReturn(new UsernamePasswordAuthenticationToken(details, null, details.getAuthorities()));
    }

    private static User account(boolean active) {
        User user = new User();
        user.setName("p1");
        user.setActivation(active);
        return user;
    }

    @Test
    void inactiveAccountWithCorrectPasswordReturns403WithReason() throws Exception {
        passwordAccepted("p1");
        when(userService.findByName("p1")).thenReturn(account(false));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p1\",\"password\":\"Bm@7391xQ\"}"))
                .andExpect(status().isForbidden())
                .andExpect(content().string(GlobalExceptionHandler.INACTIVE_ACCOUNT_MESSAGE));
        verifyNoInteractions(jwtService);
    }

    @Test
    void wrongPasswordOnInactiveAccountStillGetsGenericMessage() throws Exception {
        when(authenticationManager.authenticate(any())).thenThrow(new BadCredentialsException("Bad credentials"));

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p1\",\"password\":\"sai\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Tên đăng nhập hoặc mật khẩu không đúng."));
        verifyNoInteractions(userService);
    }

    @Test
    void activeAccountGetsToken() throws Exception {
        passwordAccepted("p1");
        when(userService.findByName("p1")).thenReturn(account(true));
        when(jwtService.generateToken("p1", "ROLE_USER")).thenReturn("token-p1");

        mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"p1\",\"password\":\"Bm@7391xQ\"}"))
                .andExpect(status().isOk())
                .andExpect(content().string("token-p1"));
    }
}
