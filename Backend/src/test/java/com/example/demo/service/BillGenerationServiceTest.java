package com.example.demo.service;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #8: tạo hóa đơn hàng loạt theo khoản thu và kỳ. */
@ExtendWith(MockitoExtension.class)
class BillGenerationServiceTest {

    @Mock private FeeService feeService;
    @Mock private FeeRepository feeRepository;
    @Mock private BillRepository billRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private BillService billService;

    @InjectMocks
    private BillGenerationService service;

    private Fee serviceFee;

    @BeforeEach
    void setUp() {
        serviceFee = fee(1L, "Phí dịch vụ", CalculationMethod.PER_M2, 10_000L, FeeCycle.MONTHLY);
        serviceFee.setSystemFee(SystemFee.SERVICE);
        // "Hôm nay" là 11/12/2026: kỳ hợp lệ từ 09/2026 đến 01/2027
        service.clock = Clock.fixed(LocalDate.of(2026, 12, 11).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
    }

    private static Fee fee(long id, String name, CalculationMethod method, Long price, FeeCycle cycle) {
        Fee fee = new Fee();
        fee.setId(id);
        fee.setName(name);
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(method);
        fee.setUnitPrice(price);
        fee.setCycle(cycle);
        fee.setDueDayOfMonth(cycle == FeeCycle.MONTHLY ? 10 : null);
        fee.setActive(true);
        return fee;
    }

    private static Apartment apartment(String number, Double area) {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber(number);
        apartment.setArea(area);
        apartment.setStatus(ApartmentStatus.OCCUPIED);
        return apartment;
    }

    private List<Bill> savedBills(int times) {
        ArgumentCaptor<Bill> captor = ArgumentCaptor.forClass(Bill.class);
        verify(billService, times(times)).saveNewBill(captor.capture(), any());
        return captor.getAllValues();
    }

    private void givenOccupied(Apartment... apartments) {
        when(apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT))
                .thenReturn(List.of(apartments));
    }

    // ---------- Tạo hàng loạt ----------

    @Test
    void perM2FeeCreatesBillForEachOccupiedApartmentAndSkipsExisting() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(1L, "2026-12")).thenReturn(Set.of("A0003"));
        givenOccupied(apartment("A0001", 70.5), apartment("A0002", 100.0), apartment("A0003", 80.0));

        BillGenerationResponse result = service.generate(1L, "2026-12");

        List<Bill> bills = savedBills(2);
        assertThat(bills).extracting(Bill::getApartmentNumber).containsExactly("A0001", "A0002");
        assertThat(bills).extracting(Bill::getAmount).containsExactly(705_000.0, 1_000_000.0);
        assertThat(bills).allSatisfy(bill -> {
            assertThat(bill.getFeeId()).isEqualTo(1L);
            assertThat(bill.getBillingPeriod()).isEqualTo("2026-12");
            assertThat(bill.getBillType()).isEqualTo(BillType.SERVICE_COST);
            assertThat(bill.getStatus()).isEqualTo(BillStatus.UNPAID);
            // Hạn thường lệ 10/12 đã qua (hôm nay 11/12) nên dời thành hôm nay + 10 ngày
            assertThat(bill.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 21));
        });
        assertThat(bills.get(0).getDescription()).isEqualTo("Phí dịch vụ tháng 12/2026 - căn hộ A0001");

        assertThat(result.createdCount()).isEqualTo(2);
        assertThat(result.totalAmount()).isEqualTo(1_705_000L);
        assertThat(result.existingApartments()).containsExactly("A0003");
        assertThat(result.message()).isEqualTo("Đã tạo 2 hóa đơn, bỏ qua 1 căn hộ đã có hóa đơn kỳ này");
    }

    @Test
    void runningTwiceForSamePeriodCreatesNothing() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(1L, "2026-12")).thenReturn(Set.of("A0001", "A0002"));
        givenOccupied(apartment("A0001", 70.0), apartment("A0002", 100.0));

        BillGenerationResponse result = service.generate(1L, "2026-12");

        verify(billService, never()).saveNewBill(any(), any());
        assertThat(result.createdCount()).isZero();
        assertThat(result.existingApartments()).containsExactly("A0001", "A0002");
        assertThat(result.message()).isEqualTo("Không có hóa đơn mới: cả 2 căn hộ đã có hóa đơn kỳ này");
    }

    @Test
    void fixedFeeUsesUnitPriceAndOtherBillType() {
        Fee cleaning = fee(5L, "Phí vệ sinh", CalculationMethod.FIXED, 50_000L, FeeCycle.MONTHLY);
        cleaning.setDueDayOfMonth(15);
        when(feeService.getById(5L)).thenReturn(cleaning);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(5L, "2027-01")).thenReturn(Set.of());
        givenOccupied(apartment("A0001", 70.0), apartment("A0002", null));

        BillGenerationResponse result = service.generate(5L, " 2027-01 ");

        List<Bill> bills = savedBills(2);
        assertThat(bills).extracting(Bill::getAmount).containsOnly(50_000.0);
        assertThat(bills).extracting(Bill::getBillType).containsOnly(BillType.OTHER);
        assertThat(bills.get(0).getDueDate()).isEqualTo(LocalDate.of(2027, 1, 15));
        assertThat(result.billingPeriod()).isEqualTo("2027-01");
    }

    @Test
    void managementFeeUsesFixedCostBillType() {
        Fee management = fee(2L, "Phí quản lý", CalculationMethod.PER_M2, 7_000L, FeeCycle.MONTHLY);
        management.setSystemFee(SystemFee.MANAGEMENT);
        assertThat(BillGenerationService.billTypeOf(management)).isEqualTo(BillType.FIXED_COST);
        assertThat(BillGenerationService.billTypeOf(serviceFee)).isEqualTo(BillType.SERVICE_COST);
    }

    @Test
    void perM2FeeSkipsApartmentWithoutArea() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(1L, "2026-12")).thenReturn(Set.of());
        givenOccupied(apartment("A0001", 70.0), apartment("A0002", null));

        BillGenerationResponse result = service.generate(1L, "2026-12");

        savedBills(1);
        assertThat(result.missingAreaApartments()).containsExactly("A0002");
        assertThat(result.message()).isEqualTo("Đã tạo 1 hóa đơn, bỏ qua 1 căn hộ chưa có diện tích");
    }

    @Test
    void oneTimeFeeUsesOncePeriodAndEndDateAsDueDate() {
        Fee elevator = fee(7L, "Phí sửa thang máy", CalculationMethod.FIXED, 200_000L, FeeCycle.ONE_TIME);
        elevator.setEndDate(LocalDate.of(2027, 1, 31));
        when(feeService.getById(7L)).thenReturn(elevator);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(7L, "ONCE")).thenReturn(Set.of());
        givenOccupied(apartment("A0001", 70.0));

        BillGenerationResponse result = service.generate(7L, null);

        Bill bill = savedBills(1).get(0);
        assertThat(bill.getBillingPeriod()).isEqualTo("ONCE");
        assertThat(bill.getDueDate()).isEqualTo(LocalDate.of(2027, 1, 31));
        assertThat(bill.getDescription()).isEqualTo("Phí sửa thang máy - căn hộ A0001");
        assertThat(result.dueDate()).isEqualTo(LocalDate.of(2027, 1, 31));
    }

    @Test
    void noOccupiedApartment() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(1L, "2026-12")).thenReturn(Set.of());
        givenOccupied();

        assertThat(service.generate(1L, "2026-12").message()).isEqualTo("Không có căn hộ nào đang có người ở");
    }

    // ---------- Dữ liệu không hợp lệ ----------

    @Test
    void voluntaryFeeIsRejected() {
        Fee fund = fee(9L, "Quỹ vì người nghèo", CalculationMethod.FREE_AMOUNT, null, FeeCycle.ONE_TIME);
        fund.setFeeType(FeeType.VOLUNTARY);
        when(feeService.getById(9L)).thenReturn(fund);

        assertThatThrownBy(() -> service.generate(9L, null))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tự nguyện không tạo hóa đơn");
        verifyNoInteractions(billService);
    }

    @Test
    void inactiveFeeIsRejected() {
        serviceFee.setActive(false);
        when(feeService.getById(1L)).thenReturn(serviceFee);

        assertThatThrownBy(() -> service.generate(1L, "2026-12")).hasMessageContaining("ngừng áp dụng");
    }

    @Test
    void missingPeriodMeansCurrentMonth() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(1L, "2026-12")).thenReturn(Set.of());
        when(apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT)).thenReturn(List.of());

        assertThat(service.generate(1L, null).billingPeriod()).isEqualTo("2026-12");
        assertThat(service.generate(1L, " ").billingPeriod()).isEqualTo("2026-12");
    }

    @Test
    void periodMustBeWithinAllowedWindow() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        String message = "Chỉ tạo được hóa đơn cho kỳ từ 09/2026 đến 01/2027 (tối đa 3 tháng trước và 1 tháng sau)";

        assertThatThrownBy(() -> service.generate(1L, "2020-01")).isInstanceOf(BusinessException.class).hasMessage(message);
        assertThatThrownBy(() -> service.generate(1L, "2099-12")).hasMessage(message);
        assertThatThrownBy(() -> service.generate(1L, "2026-08")).hasMessage(message);
        assertThatThrownBy(() -> service.generate(1L, "2027-02")).hasMessage(message);
    }

    @Test
    void windowEdgesAreAllowed() {
        when(feeService.getById(1L)).thenReturn(serviceFee);
        when(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(eq(1L), any())).thenReturn(Set.of());
        when(apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT)).thenReturn(List.of());

        assertThat(service.generate(1L, "2026-09").billingPeriod()).isEqualTo("2026-09");
        assertThat(service.generate(1L, "2027-01").billingPeriod()).isEqualTo("2027-01");
    }

    @Test
    void periodMustBeYearMonth() {
        when(feeService.getById(1L)).thenReturn(serviceFee);

        assertThatThrownBy(() -> service.generate(1L, "12/2026"))
                .hasMessage("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12");
        assertThatThrownBy(() -> service.generate(1L, "2026-13"))
                .hasMessage("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12");
    }

    @Test
    void periodMustBeWithinFeeDates() {
        serviceFee.setStartDate(LocalDate.of(2026, 12, 1));
        serviceFee.setEndDate(LocalDate.of(2027, 6, 30));
        when(feeService.getById(1L)).thenReturn(serviceFee);

        assertThatThrownBy(() -> service.generate(1L, "2026-11"))
                .hasMessage("Kỳ 11/2026 trước ngày bắt đầu thu (01/12/2026)");
        assertThatThrownBy(() -> service.generate(1L, "2027-07"))
                .hasMessage("Kỳ 07/2027 sau ngày kết thúc thu (30/06/2027)");
    }

    // ---------- Cư dân đầu tiên chuyển vào ----------

    @Test
    void firstResidentOnlyCreatesConfiguredFees() {
        Apartment apt = apartment("A0001", 39.0);
        apt.setStatus(ApartmentStatus.VACANT);
        apt.setResidentIds(new java.util.HashSet<>());
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apt);
        Fee management = fee(2L, "Phí quản lý", CalculationMethod.PER_M2, 7_000L, FeeCycle.MONTHLY);
        management.setSystemFee(SystemFee.MANAGEMENT);
        when(feeRepository.findBySystemFee(SystemFee.SERVICE)).thenReturn(Optional.of(serviceFee));
        when(feeRepository.findBySystemFee(SystemFee.MANAGEMENT)).thenReturn(Optional.of(management));

        ApartmentService apartments = new ApartmentService();
        org.springframework.test.util.ReflectionTestUtils.setField(apartments, "apartmentRepository", apartmentRepository);
        org.springframework.test.util.ReflectionTestUtils.setField(apartments, "billGenerationService", service);
        com.example.demo.entity.Resident resident = new com.example.demo.entity.Resident();
        resident.setId(12L);
        resident.setApartmentNumbers(new java.util.HashSet<>());
        apartments.updateResident(java.util.Set.of("A0001"), resident);

        assertThat(savedBills(2)).extracting(Bill::getAmount).containsExactlyInAnyOrder(390_000.0, 273_000.0);
        org.mockito.Mockito.verifyNoMoreInteractions(billService);
    }

    @Test
    void moveInCreatesServiceAndManagementBillsForCurrentMonth() {
        Fee management = fee(2L, "Phí quản lý", CalculationMethod.PER_M2, 7_000L, FeeCycle.MONTHLY);
        management.setSystemFee(SystemFee.MANAGEMENT);
        String period = "2026-12";
        when(feeRepository.findBySystemFee(SystemFee.SERVICE)).thenReturn(Optional.of(serviceFee));
        when(feeRepository.findBySystemFee(SystemFee.MANAGEMENT)).thenReturn(Optional.of(management));
        when(billRepository.existsByFeeIdAndBillingPeriodAndApartmentNumber(1L, period, "A0001")).thenReturn(false);
        when(billRepository.existsByFeeIdAndBillingPeriodAndApartmentNumber(2L, period, "A0001")).thenReturn(true);

        service.createMoveInBills(apartment("A0001", 50.0));

        Bill bill = savedBills(1).get(0);
        assertThat(bill.getFeeId()).isEqualTo(1L);
        assertThat(bill.getBillingPeriod()).isEqualTo(period);
        assertThat(bill.getAmount()).isEqualTo(500_000.0);
        assertThat(bill.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 21));
    }

    // ---------- Hạn nộp khi tạo muộn ----------

    @Test
    void dueDateKeepsRegularDayWhenNotYetPassed() {
        serviceFee.setDueDayOfMonth(15);

        assertThat(service.dueDate(serviceFee, "2026-12")).isEqualTo(LocalDate.of(2026, 12, 15));
        assertThat(service.dueDate(serviceFee, "2027-01")).isEqualTo(LocalDate.of(2027, 1, 15));
    }

    @Test
    void dueDateIsTodayPlusTenDaysWhenRegularDayHasPassed() {
        assertThat(service.dueDate(serviceFee, "2026-12")).isEqualTo(LocalDate.of(2026, 12, 21));
        assertThat(service.dueDate(serviceFee, "2026-10")).isEqualTo(LocalDate.of(2026, 12, 21));
    }

    @Test
    void dueDateOfRegularDayTodayIsKept() {
        serviceFee.setDueDayOfMonth(11);

        assertThat(service.dueDate(serviceFee, "2026-12")).isEqualTo(LocalDate.of(2026, 12, 11));
    }

    @Test
    void oneTimeFeeWithPassedEndDateGetsTenMoreDays() {
        Fee elevator = fee(7L, "Phí sửa thang máy", CalculationMethod.FIXED, 200_000L, FeeCycle.ONE_TIME);
        elevator.setEndDate(LocalDate.of(2026, 12, 1));

        assertThat(service.dueDate(elevator, BillGenerationService.ONE_TIME_PERIOD)).isEqualTo(LocalDate.of(2026, 12, 21));
    }
}
