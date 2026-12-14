package com.example.demo.service;

import com.example.demo.dto.fee.FeeConfigRequest;
import com.example.demo.dto.fee.FeeConfigResponse;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #9: cấu hình đơn giá phí dịch vụ (2.500–16.500) và phí quản lý (tối thiểu 7.000). */
@ExtendWith(MockitoExtension.class)
class FeeConfigServiceTest {

    @Mock
    private FeeRepository feeRepository;

    @Mock
    private BillRepository billRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private FeeService feeService;

    private static Fee systemFee(long id, SystemFee type, String name, long price) {
        Fee fee = new Fee();
        fee.setId(id);
        fee.setName(name);
        fee.setSystemFee(type);
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(CalculationMethod.PER_M2);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setDueDayOfMonth(10);
        fee.setUnitPrice(price);
        fee.setActive(true);
        return fee;
    }

    private static FeeConfigRequest config(Long service, Long management) {
        FeeConfigRequest request = new FeeConfigRequest();
        request.setServiceFeePerM2(service);
        request.setManagementFeePerM2(management);
        return request;
    }

    // ---------- Giá trị biên ----------

    @ParameterizedTest
    @ValueSource(longs = {2_500, 10_000, 16_500})
    void serviceFeeInsideRangeIsAccepted(long price) {
        assertThatCode(() -> feeService.checkSystemFeePrice(SystemFee.SERVICE, price)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(longs = {1_000, 2_499, 16_501})
    void serviceFeeOutsideRangeIsRejected(long price) {
        assertThatThrownBy(() -> feeService.checkSystemFeePrice(SystemFee.SERVICE, price))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Đơn giá phí dịch vụ phải từ 2.500 đến 16.500 đ/m²/tháng");
    }

    @ParameterizedTest
    @ValueSource(longs = {7_000, 50_000})
    void managementFeeFromMinimumIsAccepted(long price) {
        assertThatCode(() -> feeService.checkSystemFeePrice(SystemFee.MANAGEMENT, price)).doesNotThrowAnyException();
    }

    @ParameterizedTest
    @ValueSource(longs = {1_000, 6_999})
    void managementFeeBelowMinimumIsRejected(long price) {
        assertThatThrownBy(() -> feeService.checkSystemFeePrice(SystemFee.MANAGEMENT, price))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Đơn giá phí quản lý tối thiểu 7.000 đ/m²/tháng");
    }

    // ---------- Màn hình cấu hình ----------

    @Test
    void updateConfigSavesBothPrices() {
        Fee service = systemFee(1L, SystemFee.SERVICE, "Phí dịch vụ", 10_000);
        Fee management = systemFee(2L, SystemFee.MANAGEMENT, "Phí quản lý", 7_000);
        when(feeRepository.findBySystemFee(SystemFee.SERVICE)).thenReturn(Optional.of(service));
        when(feeRepository.findBySystemFee(SystemFee.MANAGEMENT)).thenReturn(Optional.of(management));
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));

        FeeConfigResponse result = feeService.updateConfig(config(12_000L, 8_000L));

        assertThat(result.serviceFeePerM2()).isEqualTo(12_000L);
        assertThat(result.managementFeePerM2()).isEqualTo(8_000L);
        assertThat(result.serviceFeeMin()).isEqualTo(2_500L);
        assertThat(result.serviceFeeMax()).isEqualTo(16_500L);
        assertThat(result.managementFeeMin()).isEqualTo(7_000L);
    }

    @Test
    void updateConfigWithInvalidPriceSavesNothing() {
        assertThatThrownBy(() -> feeService.updateConfig(config(12_000L, 1_000L)))
                .isInstanceOf(BusinessException.class);
        verify(feeRepository, never()).save(any());
    }

    @Test
    void editingSystemFeeThroughFeeFormAlsoChecksRange() {
        Fee management = systemFee(2L, SystemFee.MANAGEMENT, "Phí quản lý", 7_000);
        when(feeRepository.findById(2L)).thenReturn(Optional.of(management));
        when(feeRepository.existsByNameIgnoreCaseAndIdNot("Phí quản lý", 2L)).thenReturn(false);

        FeeRequest request = new FeeRequest();
        request.setName("Phí quản lý");
        request.setFeeType(FeeType.MANDATORY);
        request.setCalculationMethod(CalculationMethod.PER_M2);
        request.setCycle(FeeCycle.MONTHLY);
        request.setDueDayOfMonth(10);
        request.setUnitPrice(1_000L);

        assertThatThrownBy(() -> feeService.update(2L, request))
                .hasMessage("Đơn giá phí quản lý tối thiểu 7.000 đ/m²/tháng");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void systemFeeCannotChangeCalculationMethod() {
        Fee service = systemFee(1L, SystemFee.SERVICE, "Phí dịch vụ", 10_000);
        when(feeRepository.findById(1L)).thenReturn(Optional.of(service));
        when(feeRepository.existsByNameIgnoreCaseAndIdNot("Phí dịch vụ", 1L)).thenReturn(false);

        FeeRequest request = new FeeRequest();
        request.setName("Phí dịch vụ");
        request.setFeeType(FeeType.MANDATORY);
        request.setCalculationMethod(CalculationMethod.FIXED);
        request.setCycle(FeeCycle.MONTHLY);
        request.setDueDayOfMonth(10);
        request.setUnitPrice(10_000L);

        assertThatThrownBy(() -> feeService.update(1L, request))
                .hasMessageContaining("tính theo m²");
    }

    // ---------- Khởi tạo khoản thu hệ thống ----------

    @Test
    void ensureSystemFeesCreatesBothWhenMissing() {
        when(feeRepository.findBySystemFee(any())).thenReturn(Optional.empty());
        when(feeRepository.findByNameIgnoreCase(any())).thenReturn(Optional.empty());

        feeService.ensureSystemFees();

        ArgumentCaptor<Fee> saved = ArgumentCaptor.forClass(Fee.class);
        verify(feeRepository, times(2)).save(saved.capture());
        List<Fee> fees = saved.getAllValues();
        assertThat(fees).extracting(Fee::getSystemFee).containsExactly(SystemFee.SERVICE, SystemFee.MANAGEMENT);
        assertThat(fees).extracting(Fee::getUnitPrice).containsExactly(10_000L, 7_000L);
        assertThat(fees).allSatisfy(fee -> {
            assertThat(fee.getFeeType()).isEqualTo(FeeType.MANDATORY);
            assertThat(fee.getCalculationMethod()).isEqualTo(CalculationMethod.PER_M2);
            assertThat(fee.getCycle()).isEqualTo(FeeCycle.MONTHLY);
            assertThat(fee.isActive()).isTrue();
        });
    }

    @Test
    void ensureSystemFeesAdoptsExistingFeeAndResetsInvalidPrice() {
        // Dữ liệu cũ: "Phí quản lý" do người dùng tạo với giá 1.000 (lỗi Khánh phát hiện)
        Fee old = new Fee();
        old.setId(5L);
        old.setName("Phí quản lý");
        old.setFeeType(FeeType.MANDATORY);
        old.setCalculationMethod(CalculationMethod.PER_M2);
        old.setCycle(FeeCycle.MONTHLY);
        old.setDueDayOfMonth(15);
        old.setUnitPrice(1_000L);

        when(feeRepository.findBySystemFee(SystemFee.SERVICE))
                .thenReturn(Optional.of(systemFee(1L, SystemFee.SERVICE, "Phí dịch vụ", 10_000)));
        when(feeRepository.findBySystemFee(SystemFee.MANAGEMENT)).thenReturn(Optional.empty());
        when(feeRepository.findByNameIgnoreCase("Phí quản lý")).thenReturn(Optional.of(old));

        feeService.ensureSystemFees();

        verify(feeRepository).save(old);
        assertThat(old.getId()).isEqualTo(5L);
        assertThat(old.getSystemFee()).isEqualTo(SystemFee.MANAGEMENT);
        assertThat(old.getUnitPrice()).isEqualTo(7_000L);
        assertThat(old.getDueDayOfMonth()).isEqualTo(15);
    }

    @Test
    void ensureSystemFeesDoesNothingWhenAlreadyConfigured() {
        when(feeRepository.findBySystemFee(SystemFee.SERVICE))
                .thenReturn(Optional.of(systemFee(1L, SystemFee.SERVICE, "Phí dịch vụ", 12_000)));
        when(feeRepository.findBySystemFee(SystemFee.MANAGEMENT))
                .thenReturn(Optional.of(systemFee(2L, SystemFee.MANAGEMENT, "Phí quản lý", 9_000)));

        feeService.ensureSystemFees();

        verify(feeRepository, never()).save(any());
    }
}
