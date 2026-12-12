package com.example.demo.controller;

import com.example.demo.service.OTPService;
import com.example.demo.validation.ValidPasswordValidator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Đặt lại mật khẩu: chặn mật khẩu yếu trước khi dùng OTP, email gửi lên không còn dùng để xác thực. */
@ExtendWith(MockitoExtension.class)
class ForgotPasswordControllerTest {

    @Mock
    private OTPService otpService;

    @InjectMocks
    private ForgotPasswordController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void weakPasswordIsRejectedWithoutTouchingOtp() throws Exception {
        for (String weak : new String[]{"1", "abcdefgh", "Abcdef@1", "Matkhau@12345", "Mat khau@1"}) {
            mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                            .content("{\"username\":\"p1\",\"email\":\"p1@example.com\",\"otp\":\"123456\",\"newPassword\":\"" + weak + "\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.success").value(false))
                    .andExpect(jsonPath("$.message").value(ValidPasswordValidator.WEAK_PASSWORD_MESSAGE));
        }
        verifyNoInteractions(otpService);
    }

    @Test
    void missingPasswordIsRejected() throws Exception {
        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"p1\",\"otp\":\"123456\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(otpService);
    }

    @Test
    void otpIsCheckedAgainstUsernameNotEmail() throws Exception {
        when(otpService.verifyOTPAndChangePassword("p2", "123456", "Bm@7391xQ")).thenReturn(false);

        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"p2\",\"email\":\"p1@example.com\",\"otp\":\"123456\",\"newPassword\":\"Bm@7391xQ\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid OTP!"));
        verify(otpService).verifyOTPAndChangePassword("p2", "123456", "Bm@7391xQ");
    }

    @Test
    void strongPasswordWithValidOtpSucceeds() throws Exception {
        when(otpService.verifyOTPAndChangePassword("p1", "123456", "Bm@7391xQ")).thenReturn(true);

        mockMvc.perform(post("/api/auth/reset-password").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"p1\",\"email\":\"p1@example.com\",\"otp\":\"123456\",\"newPassword\":\"Bm@7391xQ\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));
    }
}
