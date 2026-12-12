package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Đổi mật khẩu luôn áp dụng cho tài khoản đang đăng nhập, bỏ qua userId gửi lên. */
@ExtendWith(MockitoExtension.class)
class UserControllerChangePasswordTest {

    @Mock
    private UserService userService;
    @Mock
    private ResidentService residentService;

    @InjectMocks
    private UserController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void userIdInBodyIsIgnored() throws Exception {
        User p1 = new User();
        p1.setId(3L);
        p1.setName("p1");
        when(userService.findByName("p1")).thenReturn(p1);
        when(userService.changePassword(3L, "Cu@2026xy", "Moi@2026xy")).thenReturn("success");

        mockMvc.perform(post("/api/user/change-password").contentType(MediaType.APPLICATION_JSON)
                        .principal(new UsernamePasswordAuthenticationToken("p1", null))
                        .content("{\"userId\":4,\"oldPassword\":\"Cu@2026xy\",\"newPassword\":\"Moi@2026xy\"}"))
                .andExpect(status().isOk());

        verify(userService).changePassword(3L, "Cu@2026xy", "Moi@2026xy");
        verify(userService, never()).changePassword(eq(4L), anyString(), anyString());
    }
}
