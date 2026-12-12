package com.example.demo.service;

import com.example.demo.dto.UserDTO;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Tự đăng ký ở trang công khai: căn hộ do người dùng tự khai nên tài khoản phải chờ Ban quản trị kích hoạt. */
@ExtendWith(MockitoExtension.class)
class UserServiceRegisterTest {

    @Mock private UserRepository userRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private ApartmentService apartmentService;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private ResidentService residentService;

    @InjectMocks
    private UserService userService;

    @Test
    void selfRegisteredAccountIsNotActiveUntilAdminApproves() {
        when(passwordEncoder.encode("Hk@19x7q")).thenReturn("hash");
        when(residentRepository.save(any(Resident.class))).thenAnswer(inv -> {
            Resident r = inv.getArgument(0);
            r.setId(5L);
            return r;
        });
        UserDTO dto = new UserDTO();
        dto.setName("khach1");
        dto.setPassword("Hk@19x7q");
        dto.setFullName("Khách Một");
        dto.setPhone("0912345679");
        dto.setEmail("khach1@x.vn");
        dto.setApartmentNumbers(Set.of("A0002"));

        userService.addUser(dto);

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(userRepository).save(saved.capture());
        assertThat(saved.getValue().isActivation()).isFalse();
        assertThat(saved.getValue().getRole()).isEqualTo("USER");
        assertThat(saved.getValue().getResidentId()).isEqualTo(5L);
    }
}
