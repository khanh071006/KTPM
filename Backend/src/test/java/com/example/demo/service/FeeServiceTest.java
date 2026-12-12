package com.example.demo.service;

import com.example.demo.dto.fee.FeeRequest;
import com.example.demo.entity.Fee;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class FeeServiceTest {

    @Mock
    private FeeRepository feeRepository;

    @Mock
    private BillRepository billRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private FeeService feeService;

    private FeeRequest request;

    @BeforeEach
    void setUp() {
        request = new FeeRequest();
        request.setName("  Phí vệ sinh ");
        request.setFeeType(FeeType.MANDATORY);
        request.setCalculationMethod(CalculationMethod.FIXED);
        request.setUnitPrice(50_000L);
        request.setCycle(FeeCycle.MONTHLY);
        request.setDueDayOfMonth(15);
    }

    @Test
    void createValidMonthlyFeeSavesTrimmedName() {
        when(feeRepository.existsByNameIgnoreCase("Phí vệ sinh")).thenReturn(false);
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));

        Fee saved = feeService.create(request);

        assertThat(saved.getName()).isEqualTo("Phí vệ sinh");
        assertThat(saved.getUnitPrice()).isEqualTo(50_000L);
        assertThat(saved.getDueDayOfMonth()).isEqualTo(15);
        assertThat(saved.isActive()).isTrue();
    }

    @Test
    void unitPriceHasCapByCalculationMethod() {
        request.setUnitPrice(1_000_000_000_000_000L);
        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Đơn giá cố định tối đa 100.000.000 đ/hộ, hãy kiểm tra lại số đã nhập");

        request.setCalculationMethod(CalculationMethod.PER_M2);
        request.setUnitPrice(1_000_001L);
        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Đơn giá theo m² tối đa 1.000.000 đ/m², hãy kiểm tra lại số đã nhập");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void unitPriceAtCapIsAccepted() {
        when(feeRepository.existsByNameIgnoreCase("Phí vệ sinh")).thenReturn(false);
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));
        request.setUnitPrice(100_000_000L);

        assertThat(feeService.create(request).getUnitPrice()).isEqualTo(100_000_000L);
    }

    @Test
    void oldFeeAboveCapCanStillBeStopped() {
        Fee old = new Fee();
        old.setId(9L);
        old.setName("Phí vệ sinh");
        old.setFeeType(FeeType.MANDATORY);
        old.setCalculationMethod(CalculationMethod.FIXED);
        old.setUnitPrice(1_000_000_000_000_000L);
        old.setCycle(FeeCycle.MONTHLY);
        old.setDueDayOfMonth(15);
        old.setActive(true);
        request.setUnitPrice(1_000_000_000_000_000L);
        request.setActive(false);

        assertThatCode(() -> feeService.validate(request, old)).doesNotThrowAnyException();
    }

    @Test
    void createRejectsDuplicateName() {
        when(feeRepository.existsByNameIgnoreCase("Phí vệ sinh")).thenReturn(true);

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã tồn tại");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void mandatoryFeeCannotUseFreeAmount() {
        request.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        request.setUnitPrice(null);

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("bắt buộc");
    }

    @Test
    void fixedFeeRequiresUnitPrice() {
        request.setUnitPrice(null);

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Vui lòng nhập đơn giá");
    }

    @Test
    void mandatoryMonthlyFeeRequiresDueDay() {
        request.setDueDayOfMonth(null);

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("ngày hạn nộp");
    }

    @Test
    void mandatoryOneTimeFeeRequiresFutureDeadline() {
        request.setCycle(FeeCycle.ONE_TIME);
        request.setEndDate(null);
        assertThatThrownBy(() -> feeService.create(request)).hasMessage("Vui lòng nhập hạn nộp");

        request.setEndDate(LocalDate.now().minusDays(1));
        assertThatThrownBy(() -> feeService.create(request)).hasMessageContaining("quá khứ");
    }

    @Test
    void endDateMustNotBeBeforeStartDate() {
        request.setStartDate(LocalDate.now().plusDays(10));
        request.setEndDate(LocalDate.now().plusDays(5));

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("sau hoặc trùng ngày bắt đầu");
    }

    @Test
    void voluntaryFeeWithFreeAmountHasNoUnitPrice() {
        request.setName("Quỹ vì người nghèo 2026");
        request.setFeeType(FeeType.VOLUNTARY);
        request.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        request.setUnitPrice(1000L);
        request.setCycle(FeeCycle.ONE_TIME);
        request.setDueDayOfMonth(null);
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusDays(30));
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));

        Fee saved = feeService.create(request);

        assertThat(saved.getUnitPrice()).isNull();
        assertThat(saved.isMandatory()).isFalse();
    }

    @Test
    void oldFundWithoutDatesCanStillBeStopped() {
        Fee fund = new Fee();
        fund.setId(2L);
        fund.setName("Quỹ cũ");
        fund.setFeeType(FeeType.VOLUNTARY);
        fund.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        fund.setCycle(FeeCycle.ONE_TIME);
        fund.setActive(true);
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));
        request.setName("Quỹ cũ");
        request.setFeeType(FeeType.VOLUNTARY);
        request.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        request.setUnitPrice(null);
        request.setCycle(FeeCycle.ONE_TIME);
        request.setDueDayOfMonth(null);
        request.setActive(false);

        Fee saved = feeService.update(2L, request);

        assertThat(saved.isActive()).isFalse();

        request.setActive(true);
        assertThatThrownBy(() -> feeService.update(2L, request))
                .hasMessage("Đợt đóng góp tự nguyện cần có ngày bắt đầu và ngày kết thúc");
    }

    @Test
    void voluntaryCampaignRequiresStartAndEndDate() {
        request.setName("Quỹ biển đảo");
        request.setFeeType(FeeType.VOLUNTARY);
        request.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        request.setUnitPrice(null);
        request.setCycle(FeeCycle.ONE_TIME);
        request.setDueDayOfMonth(null);
        request.setStartDate(LocalDate.now());

        assertThatThrownBy(() -> feeService.create(request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Đợt đóng góp tự nguyện cần có ngày bắt đầu và ngày kết thúc");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void systemFeeCannotBeDeleted() {
        Fee service = new Fee();
        service.setId(1L);
        service.setName("Phí dịch vụ");
        service.setSystemFee(SystemFee.SERVICE);
        when(feeRepository.findById(1L)).thenReturn(Optional.of(service));

        assertThatThrownBy(() -> feeService.delete(1L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hệ thống");
        verify(feeRepository, never()).delete(any());
    }

    @Test
    void deleteRejectsFeeThatAlreadyHasBills() {
        Fee fee = new Fee();
        fee.setId(3L);
        fee.setName("Phí vệ sinh");
        when(feeRepository.findById(3L)).thenReturn(Optional.of(fee));
        when(billRepository.existsByFeeId(3L)).thenReturn(true);

        assertThatThrownBy(() -> feeService.delete(3L))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đã có hóa đơn");
        verify(feeRepository, never()).delete(any());
    }

    // ---------- Khoản thu đã dùng thì không đổi loại / kỳ / cách tính ----------

    private Fee usedFee() {
        Fee fee = new Fee();
        fee.setId(3L);
        fee.setName("Phí vệ sinh");
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(CalculationMethod.FIXED);
        fee.setUnitPrice(50_000L);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setDueDayOfMonth(15);
        fee.setActive(true);
        when(feeRepository.findById(3L)).thenReturn(Optional.of(fee));
        return fee;
    }

    @Test
    void cannotChangeMandatoryToVoluntaryOnceBilled() {
        usedFee();
        when(billRepository.existsByFeeId(3L)).thenReturn(true);
        request.setFeeType(FeeType.VOLUNTARY);

        assertThatThrownBy(() -> feeService.update(3L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Khoản thu \"Phí vệ sinh\" đã có hóa đơn hoặc khoản nộp nên không đổi được "
                        + "loại khoản thu (bắt buộc → tự nguyện). Nếu cần, hãy ngừng áp dụng khoản này và tạo khoản thu mới");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void cannotChangeCycleOrMethodOnceItHasPayments() {
        usedFee();
        when(billRepository.existsByFeeId(3L)).thenReturn(false);
        when(paymentRepository.existsByFeeId(3L)).thenReturn(true);
        request.setCycle(FeeCycle.ONE_TIME);
        request.setCalculationMethod(CalculationMethod.PER_M2);

        assertThatThrownBy(() -> feeService.update(3L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("kỳ thu (hằng tháng → một lần), cách tính (cố định → theo m²)");
    }

    @Test
    void usedFeeCanStillChangePriceNameAndStatus() {
        usedFee();
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));
        request.setName("Phí vệ sinh 2027");
        request.setUnitPrice(60_000L);
        request.setActive(false);

        Fee saved = feeService.update(3L, request);

        assertThat(saved.getUnitPrice()).isEqualTo(60_000L);
        assertThat(saved.isActive()).isFalse();
        verify(billRepository, never()).existsByFeeId(any());
    }

    @Test
    void unusedFeeCanChangeTypeAndCycle() {
        usedFee();
        when(billRepository.existsByFeeId(3L)).thenReturn(false);
        when(paymentRepository.existsByFeeId(3L)).thenReturn(false);
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));
        request.setFeeType(FeeType.VOLUNTARY);
        request.setCalculationMethod(CalculationMethod.FREE_AMOUNT);
        request.setUnitPrice(null);
        request.setCycle(FeeCycle.ONE_TIME);
        request.setDueDayOfMonth(null);
        request.setStartDate(LocalDate.now());
        request.setEndDate(LocalDate.now().plusDays(30));

        Fee saved = feeService.update(3L, request);

        assertThat(saved.getFeeType()).isEqualTo(FeeType.VOLUNTARY);
        assertThat(saved.getCycle()).isEqualTo(FeeCycle.ONE_TIME);
    }
}
