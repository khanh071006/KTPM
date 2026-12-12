package com.example.demo.service;

import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** A2, A3: xóa tài khoản cùng hồ sơ cư dân, chặn chủ hộ còn thành viên trước khi xóa gì. */
@ExtendWith(MockitoExtension.class)
class UserServiceDeleteTest {

    @Mock
    private UserRepository userRepository;
    @Mock
    private ResidentRepository residentRepository;
    @Mock
    private ApartmentService apartmentService;
    @Mock
    private ResidentService residentService;

    @InjectMocks
    private UserService userService;

    @Test
    void blockedHeadIsNotDeletedAtAll() {
        when(userRepository.findById(7L)).thenReturn(Optional.of(user(7L, 1L)));
        doThrow(new IllegalArgumentException("Không thể xóa chủ hộ Nguyễn Văn An vì căn hộ A101 còn 1 thành viên."))
                .when(residentService).checkCanDelete(1L);

        assertThrows(IllegalArgumentException.class, () -> userService.deleteUserAndResident(7L));

        verify(userRepository, never()).delete(any());
        verify(apartmentService, never()).deleteResident(any(Resident.class));
        verify(residentService, never()).deleteResident(any());
    }

    @Test
    void deletesAccountAndResident() {
        User user = user(7L, 1L);
        Resident resident = new Resident();
        resident.setId(1L);
        when(userRepository.findById(7L)).thenReturn(Optional.of(user));
        when(residentRepository.findById(1L)).thenReturn(Optional.of(resident));
        when(residentService.deleteResident(1L)).thenReturn(true);

        assertTrue(userService.deleteUserAndResident(7L));

        verify(apartmentService).deleteResident(resident);
        verify(userRepository).delete(user);
        verify(residentService).deleteResident(1L);
    }

    @Test
    void unknownUserReturnsFalse() {
        when(userRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(userService.deleteUserAndResident(99L));
        verifyNoInteractions(residentService);
    }

    private static User user(Long id, Long residentId) {
        User user = new User();
        user.setId(id);
        user.setResidentId(residentId);
        return user;
    }
}
