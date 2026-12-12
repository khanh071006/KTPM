package com.example.demo.service;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.dto.vehicle.ParkingFeeResponse;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Vehicle;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.VehicleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static com.example.demo.service.VehicleServiceTest.apartment;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Issue #20: khoản thu "Phí gửi xe" và hóa đơn gửi xe hằng tháng. */
@ExtendWith(MockitoExtension.class)
class ParkingBillServiceTest {

    @Mock private FeeRepository feeRepository;
    @Mock private VehicleRepository vehicleRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private BillRepository billRepository;
    @Mock private BillGenerationService billGenerationService;
    @Mock private BillService billService;

    @InjectMocks
    private ParkingBillService parkingBillService;

    private Fee parkingFee;

    @BeforeEach
    void setUp() {
        parkingFee = new Fee();
        parkingFee.setId(12L);
        parkingFee.setName("Phí gửi xe");
        parkingFee.setSystemFee(SystemFee.PARKING);
        parkingFee.setFeeType(FeeType.MANDATORY);
        parkingFee.setCalculationMethod(CalculationMethod.FIXED);
        parkingFee.setCycle(FeeCycle.MONTHLY);
        parkingFee.setDueDayOfMonth(10);
        parkingFee.setActive(true);
    }

    @Test
    void amountIsMotorbikesTimes70kPlusCarsTimes1200k() {
        assertThat(ParkingBillService.amount(2, 1)).isEqualTo(1_340_000L);
        assertThat(ParkingBillService.amount(1, 0)).isEqualTo(70_000L);
        assertThat(ParkingBillService.amount(0, 2)).isEqualTo(2_400_000L);
    }

    @Test
    void generateCreatesOneBillPerHouseholdWithVehicles() {
        stubPeriod();
        when(vehicleRepository.findAllByOrderByApartmentNumberAscLicensePlateAsc()).thenReturn(List.of(
                vehicle("A0001", VehicleType.XE_MAY), vehicle("A0001", VehicleType.XE_MAY), vehicle("A0001", VehicleType.O_TO),
                vehicle("A0002", VehicleType.XE_MAY)));
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(12L, "2026-12")).thenReturn(Set.of());
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment("A0001", ApartmentStatus.OCCUPIED));
        when(apartmentRepository.findByApartmentNumber("A0002")).thenReturn(apartment("A0002", ApartmentStatus.RENT));

        BillGenerationResponse result = parkingBillService.generate("2026-12");

        ArgumentCaptor<Bill> bills = ArgumentCaptor.forClass(Bill.class);
        verify(billService, times(2)).saveNewBill(bills.capture(), any());
        Bill first = bills.getAllValues().get(0);
        assertThat(first.getFeeId()).isEqualTo(12L);
        assertThat(first.getBillType()).isEqualTo(BillType.PARKING);
        assertThat(first.getAmount()).isEqualTo(1_340_000.0);
        assertThat(first.getStatus()).isEqualTo(BillStatus.UNPAID);
        assertThat(first.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 22));
        assertThat(first.getDescription()).isEqualTo("Phí gửi xe tháng 12/2026 - căn hộ A0001 (2 xe máy, 1 ô tô)");
        assertThat(bills.getAllValues().get(1).getDescription()).isEqualTo("Phí gửi xe tháng 12/2026 - căn hộ A0002 (1 xe máy)");

        assertThat(result.createdCount()).isEqualTo(2);
        assertThat(result.totalAmount()).isEqualTo(1_410_000L);
        assertThat(result.billingPeriod()).isEqualTo("2026-12");
        assertThat(result.message()).isEqualTo("Đã tạo 2 hóa đơn");
    }

    @Test
    void generateSkipsBilledAndVacantApartments() {
        stubPeriod();
        when(vehicleRepository.findAllByOrderByApartmentNumberAscLicensePlateAsc()).thenReturn(List.of(
                vehicle("A0001", VehicleType.XE_MAY), vehicle("A0002", VehicleType.O_TO), vehicle("A0003", VehicleType.XE_MAY)));
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(12L, "2026-12")).thenReturn(Set.of("A0001"));
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment("A0001", ApartmentStatus.OCCUPIED));
        when(apartmentRepository.findByApartmentNumber("A0002")).thenReturn(apartment("A0002", ApartmentStatus.VACANT));
        when(apartmentRepository.findByApartmentNumber("A0003")).thenReturn(apartment("A0003", ApartmentStatus.OCCUPIED));

        BillGenerationResponse result = parkingBillService.generate("2026-12");

        verify(billService, times(1)).saveNewBill(any(), any());
        assertThat(result.existingApartments()).containsExactly("A0001");
        assertThat(result.message())
                .isEqualTo("Đã tạo 1 hóa đơn, bỏ qua 1 căn hộ đã có hóa đơn kỳ này, bỏ qua 1 căn hộ đang trống nhưng còn xe đăng ký");
    }

    @Test
    void generateWithoutVehiclesCreatesNothing() {
        stubPeriod();
        when(vehicleRepository.findAllByOrderByApartmentNumberAscLicensePlateAsc()).thenReturn(List.of());

        BillGenerationResponse result = parkingBillService.generate("2026-12");

        assertThat(result.createdCount()).isZero();
        assertThat(result.message()).isEqualTo("Chưa có hộ nào đăng ký phương tiện");
        verifyNoInteractions(billService);
    }

    @Test
    void inactiveFeeCannotGenerate() {
        parkingFee.setActive(false);
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.of(parkingFee));

        assertThatThrownBy(() -> parkingBillService.generate("2026-12"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Khoản thu \"Phí gửi xe\" đã ngừng áp dụng");
    }

    @Test
    void invalidPeriodErrorComesFromSharedRule() {
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.of(parkingFee));
        when(billGenerationService.resolvePeriod(parkingFee, "2026-06"))
                .thenThrow(new BusinessException("Chỉ tạo được hóa đơn cho kỳ từ 09/2026 đến 01/2027"));

        assertThatThrownBy(() -> parkingBillService.generate("2026-06")).isInstanceOf(BusinessException.class);
        verifyNoInteractions(billService);
    }

    @Test
    void summaryCountsVehiclesAndHouseholds() {
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.of(parkingFee));
        when(vehicleRepository.findAll()).thenReturn(List.of(
                vehicle("A0001", VehicleType.XE_MAY), vehicle("A0001", VehicleType.O_TO), vehicle("A0002", VehicleType.XE_MAY)));

        ParkingFeeResponse summary = parkingBillService.summary();

        assertThat(summary.feeId()).isEqualTo(12L);
        assertThat(summary.motorbikePrice()).isEqualTo(70_000L);
        assertThat(summary.carPrice()).isEqualTo(1_200_000L);
        assertThat(summary.motorbikeCount()).isEqualTo(2);
        assertThat(summary.carCount()).isEqualTo(1);
        assertThat(summary.householdCount()).isEqualTo(2);
        assertThat(summary.expectedTotal()).isEqualTo(1_340_000L);
    }

    @Test
    void ensureParkingFeeCreatesSystemFeeOnce() {
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.empty());
        when(feeRepository.findByNameIgnoreCase("Phí gửi xe")).thenReturn(Optional.empty());

        parkingBillService.ensureParkingFee();

        ArgumentCaptor<Fee> saved = ArgumentCaptor.forClass(Fee.class);
        verify(feeRepository).save(saved.capture());
        Fee fee = saved.getValue();
        assertThat(fee.getName()).isEqualTo("Phí gửi xe");
        assertThat(fee.getSystemFee()).isEqualTo(SystemFee.PARKING);
        assertThat(fee.getFeeType()).isEqualTo(FeeType.MANDATORY);
        assertThat(fee.getCycle()).isEqualTo(FeeCycle.MONTHLY);
        assertThat(fee.getUnitPrice()).isNull();
        assertThat(fee.getDueDayOfMonth()).isEqualTo(10);
    }

    @Test
    void ensureParkingFeeKeepsExistingAndAvoidsNameClash() {
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.of(parkingFee));
        parkingBillService.ensureParkingFee();
        verify(feeRepository, never()).save(any());

        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.empty());
        when(feeRepository.findByNameIgnoreCase("Phí gửi xe")).thenReturn(Optional.of(new Fee()));
        parkingBillService.ensureParkingFee();
        ArgumentCaptor<Fee> saved = ArgumentCaptor.forClass(Fee.class);
        verify(feeRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Phí gửi xe (hệ thống)");
    }

    private void stubPeriod() {
        when(feeRepository.findBySystemFee(SystemFee.PARKING)).thenReturn(Optional.of(parkingFee));
        when(billGenerationService.resolvePeriod(parkingFee, "2026-12")).thenReturn("2026-12");
        when(billGenerationService.dueDate(eq(parkingFee), eq("2026-12"))).thenReturn(LocalDate.of(2026, 12, 22));
    }

    private static Vehicle vehicle(String apartment, VehicleType type) {
        Vehicle vehicle = new Vehicle();
        vehicle.setLicensePlate(apartment + type);
        vehicle.setApartmentNumber(apartment);
        vehicle.setType(type);
        return vehicle;
    }
}
