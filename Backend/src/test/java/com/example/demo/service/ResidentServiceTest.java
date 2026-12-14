package com.example.demo.service;

import com.example.demo.dto.ResidentDTO;
import com.example.demo.entity.ManualNotification;
import com.example.demo.entity.Resident;
import com.example.demo.repository.ManualNotificationRepository;
import com.example.demo.repository.NotificationRepository;
import com.example.demo.repository.ResidentRepository;
import com.example.demo.repository.ResidentChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/** Lỗi nhóm A phần nhân khẩu (test lớn 12/12): A1, A2, A3 và A6 (ngày sinh, CCCD). */
@ExtendWith(MockitoExtension.class)
class ResidentServiceTest {

    @Mock
    private ResidentRepository residentRepository;
    @Mock
    private NotificationRepository notificationRepository;
    @Mock
    private ManualNotificationRepository manualNotificationRepository;

    @Mock
    private ResidentChangeRepository residentChangeRepository;

    @InjectMocks
    private ResidentService residentService;

    @BeforeEach
    void setUp() {
        residentService.clock = Clock.fixed(LocalDate.of(2026, 12, 12).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
    }

    // ===================== A1: chủ hộ chuyển căn / thôi làm chủ hộ =====================

    @Test
    void headMovingToAnotherApartmentIsBlockedWhenOldHouseholdStillHasMembers() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        Resident child = resident(2L, "Nguyễn Văn Bình", false, "A101");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.findByApartmentNumber("A101")).thenReturn(List.of(head, child));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> residentService.validateResidentRules(1L, dto(true, "Chủ hộ", "A102")));

        assertTrue(ex.getMessage().contains("Căn hộ A101 còn 1 thành viên"), ex.getMessage());
        assertTrue(ex.getMessage().contains("chuyển Nguyễn Văn An sang căn hộ khác"), ex.getMessage());
    }

    @Test
    void headChangingRelationshipIsBlockedWhenHouseholdStillHasMembers() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        Resident child = resident(2L, "Nguyễn Văn Bình", false, "A101");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.findByApartmentNumber("A101")).thenReturn(List.of(head, child));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> residentService.validateResidentRules(1L, dto(false, "Con", "A101")));

        assertTrue(ex.getMessage().contains("đổi quan hệ của Nguyễn Văn An"), ex.getMessage());
    }

    @Test
    void headLivingAloneCanMoveToApartmentWithoutHead() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.findByApartmentNumber("A101")).thenReturn(List.of(head));
        when(residentRepository.existsHeadInApartment("A102", 1L)).thenReturn(false);

        assertDoesNotThrow(() -> residentService.validateResidentRules(1L, dto(true, "Chủ hộ", "A102")));
    }

    @Test
    void headStayingHeadInSameApartmentIsAllowed() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.existsHeadInApartment("A101", 1L)).thenReturn(false);

        assertDoesNotThrow(() -> residentService.validateResidentRules(1L, dto(true, "Chủ hộ", "A101")));
        verify(residentRepository, never()).findByApartmentNumber(anyString());
    }

    @Test
    void memberMovingToApartmentWithHeadIsAllowed() {
        Resident child = resident(2L, "Nguyễn Văn Bình", false, "A101");
        when(residentRepository.findById(2L)).thenReturn(Optional.of(child));
        when(residentRepository.existsHeadInApartment("A102", 2L)).thenReturn(true);

        assertDoesNotThrow(() -> residentService.validateResidentRules(2L, dto(false, "Con", "A102")));
    }

    // ===================== A2: xóa cư dân có thông báo =====================

    @Test
    void deleteRemovesNotificationsAndManualRecipientsBeforeResident() {
        Resident resident = resident(5L, "Trần Thị Cúc", false, "A101");
        Resident other = resident(6L, "Lê Văn Dũng", false, "A102");
        ManualNotification sent = new ManualNotification();
        sent.setResidents(new ArrayList<>(List.of(resident, other)));
        when(residentRepository.findById(5L)).thenReturn(Optional.of(resident));
        when(manualNotificationRepository.findByResidentId(5L)).thenReturn(List.of(sent));

        assertTrue(residentService.deleteResident(5L));

        InOrder order = inOrder(notificationRepository, residentRepository);
        order.verify(notificationRepository).deleteByResidentId(5L);
        order.verify(residentRepository).delete(resident);
        assertEquals(List.of(other), sent.getResidents());
    }

    @Test
    void deleteUnknownResidentReturnsFalse() {
        when(residentRepository.findById(99L)).thenReturn(Optional.empty());

        assertFalse(residentService.deleteResident(99L));
        verify(residentRepository, never()).delete(any());
    }

    // ===================== A3: chặn xóa chủ hộ khi hộ còn thành viên =====================

    @Test
    void cannotDeleteHeadWhileHouseholdHasMembers() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        Resident wife = resident(3L, "Phạm Thị Hoa", false, "A101");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.findByApartmentNumber("A101")).thenReturn(List.of(head, wife));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> residentService.checkCanDelete(1L));
        assertTrue(ex.getMessage().contains("Không thể xóa chủ hộ Nguyễn Văn An vì căn hộ A101 còn 1 thành viên"),
                ex.getMessage());
    }

    @Test
    void headLivingAloneAndMembersCanBeDeleted() {
        Resident head = resident(1L, "Nguyễn Văn An", true, "A101");
        Resident member = resident(2L, "Nguyễn Văn Bình", false, "A102");
        when(residentRepository.findById(1L)).thenReturn(Optional.of(head));
        when(residentRepository.findById(2L)).thenReturn(Optional.of(member));
        when(residentRepository.findByApartmentNumber("A101")).thenReturn(List.of(head));

        assertDoesNotThrow(() -> residentService.checkCanDelete(1L));
        assertDoesNotThrow(() -> residentService.checkCanDelete(2L));
    }

    // ===================== A6: ngày sinh, CCCD =====================

    @Test
    void dateOfBirthBefore1900IsRejected() {
        ResidentDTO dto = dto(true, "Chủ hộ");
        dto.setDateOfBirth(LocalDate.of(1899, 12, 31));
        dto.setCitizenId("001099000001");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> residentService.validateResidentRules(null, dto));
        assertEquals("Ngày sinh không được trước ngày 01/01/1900.", ex.getMessage());
    }

    @Test
    void childUnder14MayLeaveCitizenIdBlank() {
        ResidentDTO dto = dto(true, "Chủ hộ");
        dto.setDateOfBirth(LocalDate.of(2012, 12, 13)); // 13 tuổi vào ngày 12/12/2026
        dto.setCitizenId("");

        assertDoesNotThrow(() -> residentService.validateResidentRules(null, dto));
    }

    @Test
    void residentFrom14MustHaveCitizenId() {
        ResidentDTO dto = dto(true, "Chủ hộ");
        dto.setDateOfBirth(LocalDate.of(2012, 12, 12)); // tròn 14 tuổi
        dto.setCitizenId(" ");

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> residentService.validateResidentRules(null, dto));
        assertTrue(ex.getMessage().startsWith("Cư dân từ 14 tuổi trở lên phải có số CCCD"), ex.getMessage());
    }

    // ===================== Hỗ trợ =====================

    private static Resident resident(Long id, String name, boolean head, String... apartments) {
        Resident r = new Resident();
        r.setId(id);
        r.setFullName(name);
        r.setHouseholdHead(head);
        r.setRelationshipToHead(head ? "Chủ hộ" : "Con");
        r.setApartmentNumbers(new HashSet<>(Set.of(apartments)));
        return r;
    }

    private static ResidentDTO dto(boolean head, String relationship, String... apartments) {
        ResidentDTO dto = new ResidentDTO();
        dto.setHouseholdHead(head);
        dto.setRelationshipToHead(relationship);
        dto.setApartmentNumbers(new HashSet<>(Set.of(apartments)));
        return dto;
    }
}
