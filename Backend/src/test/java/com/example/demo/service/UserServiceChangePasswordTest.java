package com.example.demo.service;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import com.example.demo.validation.ValidPasswordValidator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Đổi mật khẩu ở màn hồ sơ phải theo cùng quy tắc mật khẩu mạnh như khi đăng ký. */
@ExtendWith(MockitoExtension.class)
class UserServiceChangePasswordTest {

    @Mock
    private UserRepository userRepository;
    @Spy
    private PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @InjectMocks
    private UserService userService;

    @Test
    void weakNewPasswordIsRejected() {
        User user = user("Cu@2026xy");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        assertEquals(ValidPasswordValidator.WEAK_PASSWORD_MESSAGE, userService.changePassword(3L, "Cu@2026xy", "1"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void wrongOldPasswordStillReportedFirst() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("Cu@2026xy")));

        assertEquals("error_wrong_old_password", userService.changePassword(3L, "sai", "1"));
    }

    @Test
    void missingOldPasswordIsWrongPasswordNot500() {
        when(userRepository.findById(3L)).thenReturn(Optional.of(user("Cu@2026xy")));

        assertEquals("error_wrong_old_password", userService.changePassword(3L, null, "Moi@2026xy"));
        verify(userRepository, never()).save(any());
    }

    @Test
    void strongNewPasswordIsSaved() {
        User user = user("Cu@2026xy");
        when(userRepository.findById(3L)).thenReturn(Optional.of(user));

        assertEquals("success", userService.changePassword(3L, "Cu@2026xy", "Moi@2026xy"));
        assertTrue(passwordEncoder.matches("Moi@2026xy", user.getPassword()));
        verify(userRepository).save(user);
    }

    private User user(String rawPassword) {
        User user = new User();
        user.setId(3L);
        user.setPassword(new BCryptPasswordEncoder().encode(rawPassword));
        return user;
    }
}
