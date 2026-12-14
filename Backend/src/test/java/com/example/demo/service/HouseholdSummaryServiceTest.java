package com.example.demo.service;

import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Notification;
import com.example.demo.entity.Resident;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.VehicleType;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.ResidentChangeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Trang "Hộ của tôi": chỉ dữ liệu căn của cư dân, tính đúng nợ, quá hạn, chờ xác nhận. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class HouseholdSummaryServiceTest {

    @Mock private ResidentAccessService access;
    @Mock private ApartmentService apartmentService;
    @Mock private ResidentService residentService;
    @Mock private BillRepository billRepository;
    @Mock private VehicleService vehicleService;
    @Mock private ResidentChangeRepository residentChangeRepository;
    @Mock private NotificationService notificationService;

    private HouseholdSummaryService service;
    private Resident me;

    @BeforeEach
    void setUp() {
        service = new HouseholdSummaryService(access, apartmentService, residentService, billRepository,
                vehicleService, residentChangeRepository, notificationService);
        me = new Resident();
        me.setId(11L);
        me.setFullName("Nguyễn Văn A");
        me.setHouseholdHead(true);
        me.setApartmentNumbers(Set.of("A0002"));
        Resident wife = new Resident();
        wife.setId(12L);
        wife.setFullName("Trần Thị B");
        wife.setRelationshipToHead("Vợ");

        Apartment apt = new Apartment();
        apt.setApartmentNumber("A0002");
        apt.setFloor(3);
        apt.setResidentIds(new HashSet<>(Set.of(12L)));

        when(access.currentResident("p1")).thenReturn(me);
        when(access.apartmentNumbersOf("p1")).thenReturn(new LinkedHashSet<>(List.of("A0002")));
        when(apartmentService.getApartmentByNumber("A0002")).thenReturn(apt);
        when(residentService.findByIdIn(any())).thenReturn(Set.of(me, wife));
        when(vehicleService.byApartments(List.of("A0002"))).thenReturn(List.of(new VehicleResponse(1L, "30A-123.45",
                VehicleType.O_TO, "Ô tô", "A0002", null, LocalDateTime.now(), "T-1", "B1", "015", "Nguyễn Văn A")));
        when(residentChangeRepository.search(null, "A0002", null)).thenReturn(List.of());

        Bill overdue = bill(1L, 100000, LocalDate.now().minusDays(3), BillStatus.UNPAID);
        Bill pending = bill(2L, 50000, LocalDate.now().plusDays(5), BillStatus.UNPAID);
        pending.setTransferReportedAt(LocalDateTime.now());
        Bill paid = bill(3L, 70000, LocalDate.now().minusDays(30), BillStatus.PAID);
        when(billRepository.findByApartmentNumberOrderByDueDateDescIdDesc("A0002")).thenReturn(List.of(pending, overdue, paid));

        Notification unread = new Notification();
        unread.setMessage("Lịch cắt nước");
        Notification read = new Notification();
        read.setMessage("Chào mừng");
        read.setRead(true);
        when(notificationService.getResidentNotifications(me)).thenReturn(List.of(unread, read));
    }

    private static Bill bill(Long id, double amount, LocalDate due, BillStatus status) {
        Bill b = new Bill();
        b.setId(id);
        b.setApartmentNumber("A0002");
        b.setAmount(amount);
        b.setDueDate(due);
        b.setStatus(status);
        b.setDescription("HĐ " + id);
        return b;
    }

    @Test
    @SuppressWarnings("unchecked")
    void summarizesOwnHouseholdOnly() {
        Map<String, Object> s = service.summary("p1");

        assertThat(s.get("fullName")).isEqualTo("Nguyễn Văn A");
        assertThat(s.get("unpaidTotal")).isEqualTo(150000.0);
        assertThat(s.get("unpaidCount")).isEqualTo(2);
        assertThat(s.get("overdueCount")).isEqualTo(1);
        assertThat(s.get("pendingCount")).isEqualTo(1);
        assertThat(s.get("unreadNotifications")).isEqualTo(1);

        List<Map<String, Object>> apartments = (List<Map<String, Object>>) s.get("apartments");
        assertThat(apartments).hasSize(1);
        Map<String, Object> apt = apartments.get(0);
        List<Map<String, Object>> members = (List<Map<String, Object>>) apt.get("members");
        assertThat(members).extracting(m -> m.get("fullName")).containsExactly("Nguyễn Văn A", "Trần Thị B");
        assertThat(members.get(0)).doesNotContainKey("citizenId");
        assertThat(members.get(0).get("isMe")).isEqualTo(true);
        assertThat((List<?>) apt.get("vehicles")).hasSize(1);

        List<Map<String, Object>> bills = (List<Map<String, Object>>) apt.get("bills");
        assertThat(bills).extracting(b -> b.get("status")).containsExactly("PENDING", "UNPAID", "PAID");
        assertThat(bills.get(1).get("overdue")).isEqualTo(true);
        assertThat(bills.get(2).get("overdue")).isEqualTo(false);

        verify(apartmentService, never()).getApartmentByNumber(eq("A0003"));
    }

    @Test
    void accountWithoutResidentProfileGetsEmptySummary() {
        when(access.currentResident("staff")).thenReturn(null);
        when(access.apartmentNumbersOf("staff")).thenReturn(new LinkedHashSet<>());

        Map<String, Object> s = service.summary("staff");

        assertThat((List<?>) s.get("apartments")).isEmpty();
        assertThat(s.get("unpaidCount")).isEqualTo(0);
        verifyNoInteractions(notificationService);
    }
}
