package com.example.demo.controller;

import com.example.demo.entity.User;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import java.security.Principal;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

/** /admin/change-password: lỗi phải trả 400, không trả 200 kèm thông báo lỗi. */
@ExtendWith(MockitoExtension.class)
class AdminControllerChangePasswordTest {

    @Mock private UserService userService;

    @InjectMocks
    private AdminController controller;

    private final Principal admin = () -> "admin";

    private void givenAdmin() {
        User user = new User();
        user.setId(1L);
        user.setName("admin");
        when(userService.findByName("admin")).thenReturn(user);
    }

    @Test
    void wrongOldPasswordIs400() {
        givenAdmin();
        when(userService.changePassword(1L, "sai", "Moi@2026x")).thenReturn("error_wrong_old_password");

        ResponseEntity<Map<String, String>> res = controller.changePassword(
                Map.of("oldPassword", "sai", "newPassword", "Moi@2026x"), admin);

        assertThat(res.getStatusCode().value()).isEqualTo(400);
        assertThat(res.getBody()).containsEntry("message", "error_wrong_old_password");
    }

    @Test
    void successIs200() {
        givenAdmin();
        when(userService.changePassword(1L, "Cu@2026xy", "Moi@2026x")).thenReturn("success");

        ResponseEntity<Map<String, String>> res = controller.changePassword(
                Map.of("oldPassword", "Cu@2026xy", "newPassword", "Moi@2026x"), admin);

        assertThat(res.getStatusCode().value()).isEqualTo(200);
    }
}
