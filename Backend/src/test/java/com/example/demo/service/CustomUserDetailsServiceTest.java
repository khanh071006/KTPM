package com.example.demo.service;

import com.example.demo.entity.User;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

/** Tài khoản chưa kích hoạt vẫn được nạp để Spring kiểm tra mật khẩu trước; AuthController chặn sau. */
@ExtendWith(MockitoExtension.class)
class CustomUserDetailsServiceTest {

    @Mock
    private UserRepository userRepository;
    @InjectMocks
    private CustomUserDetailsService service;

    @Test
    void inactiveAccountIsLoadedSoPasswordIsCheckedFirst() {
        User user = new User();
        user.setName("p1");
        user.setPassword("hash");
        user.setRole("USER");
        user.setActivation(false);
        when(userRepository.findByName("p1")).thenReturn(user);

        UserDetails details = service.loadUserByUsername("p1");

        assertEquals("p1", details.getUsername());
        assertTrue(details.isEnabled());
    }

    @Test
    void unknownAccountThrowsNotFound() {
        when(userRepository.findByName("ma")).thenReturn(null);

        assertThrows(UsernameNotFoundException.class, () -> service.loadUserByUsername("ma"));
    }
}
