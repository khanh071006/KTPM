package com.example.demo.service;

import com.example.demo.entity.*;
import com.example.demo.enums.*;
import com.example.demo.repository.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.*;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/** Dashboard tòa nhà: đếm căn, hộ, nhân khẩu, biến động, xe và tuổi nợ đúng. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BuildingOverviewServiceTest {

    @Mock private ApartmentRepository apartmentRepository;
    @Mock private ResidentRepository residentRepository;
    @Mock private ResidentChangeRepository residentChangeRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private BillRepository billRepository;
    @Mock private PaymentRepository paymentRepository;
    @InjectMocks private BuildingOverviewService service;

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 14);

    private static Apartment apt(String no, int floor, ApartmentStatus status, Long... residents) {
        Apartment a = new Apartment();
        a.setApartmentNumber(no);
        a.setFloor(floor);
        a.setStatus(status);
        a.setType(ApartmentType.STANDARD);
        a.setResidentIds(new HashSet<>(Arrays.asList(residents)));
        return a;
    }

    private static Resident resident(Long id, boolean head, ResidentStatus status) {
        Resident r = new Resident();
        r.setId(id);
        r.setHouseholdHead(head);
        r.setStatus(status);
        r.setGender("Nam");
        return r;
    }

    private static Bill bill(String apt, double amount, LocalDate due) {
        Bill b = new Bill();
        b.setApartmentNumber(apt);
        b.setAmount(amount);
        b.setDueDate(due);
        b.setStatus(BillStatus.UNPAID);
        return b;
    }

    @Test
    @SuppressWarnings("unchecked")
    void countsBuildingFigures() {
        when(apartmentRepository.findAll()).thenReturn(List.of(
                apt("A0101", 1, ApartmentStatus.OCCUPIED, 1L, 2L),
                apt("A0102", 1, ApartmentStatus.RENT, 3L),
                apt("A0201", 2, ApartmentStatus.VACANT),
                apt("A0202", 2, ApartmentStatus.OCCUPIED, 4L)));
        Resident staff = resident(9L, false, null); // tài khoản nhân viên, không thuộc căn nào
        staff.setApartmentNumbers(Set.of());
        when(residentRepository.findAll()).thenReturn(List.of(
                resident(1L, true, ResidentStatus.THUONGTRU), resident(2L, false, ResidentStatus.THUONGTRU),
                resident(3L, true, ResidentStatus.TAMTRU), resident(4L, true, ResidentStatus.TAMVANG), staff));
        ResidentChange in = new ResidentChange();
        in.setChangeType(ResidentChangeType.MOVE_IN);
        in.setStartDate(LocalDate.of(2026, 12, 2));
        ResidentChange old = new ResidentChange();
        old.setChangeType(ResidentChangeType.MOVE_OUT);
        old.setStartDate(LocalDate.of(2025, 1, 1)); // ngoài 6 tháng, không tính
        when(residentChangeRepository.findAll()).thenReturn(List.of(in, old));
        Vehicle car = new Vehicle();
        car.setType(VehicleType.O_TO);
        Vehicle bike = new Vehicle();
        bike.setType(VehicleType.XE_MAY);
        when(vehicleRepository.findAll()).thenReturn(List.of(car, bike));
        Bill pending = bill("A0102", 50000, TODAY.plusDays(3));
        pending.setTransferReportedAt(TODAY.atStartOfDay());
        when(billRepository.findByStatus(BillStatus.UNPAID)).thenReturn(List.of(
                bill("A0101", 100000, TODAY.minusDays(10)),   // quá hạn 1-30
                bill("A0101", 200000, TODAY.minusDays(100)),  // quá hạn >90
                pending));
        Payment p = new Payment();
        p.setAmount(300000.0);
        when(paymentRepository.search(any(), any(), any(), any())).thenReturn(List.of(p));

        Map<String, Object> o = service.overview(TODAY);

        Map<String, Object> a = (Map<String, Object>) o.get("apartments");
        assertThat(a.get("total")).isEqualTo(4L);
        assertThat(a.get("households")).isEqualTo(3L);
        assertThat(a.get("occupancyRate")).isEqualTo(75.0);
        assertThat((Map<String, Long>) a.get("byStatus")).containsEntry("RENT", 1L).containsEntry("VACANT", 1L);
        assertThat((List<?>) a.get("byFloor")).hasSize(2);

        Map<String, Object> r = (Map<String, Object>) o.get("residents");
        assertThat(r.get("total")).isEqualTo(4L);
        assertThat(r.get("householdHeads")).isEqualTo(3L);
        assertThat((Map<String, Long>) r.get("byStatus")).containsEntry("TAMTRU", 1L);

        List<Map<String, Object>> mv = (List<Map<String, Object>>) o.get("movements");
        assertThat(mv).hasSize(6);
        assertThat(mv.get(5).get("month")).isEqualTo("2026-12");
        assertThat(mv.get(5).get("MOVE_IN")).isEqualTo(1L);
        assertThat(mv.stream().mapToLong(m -> (Long) m.get("MOVE_OUT")).sum()).isZero();

        assertThat(((Map<String, Object>) o.get("vehicles")).get("cars")).isEqualTo(1L);

        Map<String, Object> f = (Map<String, Object>) o.get("finance");
        assertThat(f.get("unpaidTotal")).isEqualTo(350000.0);
        assertThat(f.get("overdueTotal")).isEqualTo(300000.0);
        assertThat(f.get("pendingTransfers")).isEqualTo(1L);
        assertThat(f.get("collectedThisMonth")).isEqualTo(300000.0);
        List<Map<String, Object>> aging = (List<Map<String, Object>>) f.get("overdueAging");
        assertThat(aging.get(0).get("amount")).isEqualTo(100000.0);
        assertThat(aging.get(3).get("amount")).isEqualTo(200000.0);
        List<Map<String, Object>> top = (List<Map<String, Object>>) f.get("topDebtors");
        assertThat(top.get(0).get("apartmentNumber")).isEqualTo("A0101");
        assertThat(top.get(0).get("overdueAmount")).isEqualTo(300000.0);
    }
}
