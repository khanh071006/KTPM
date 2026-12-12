package com.example.demo.service;

import com.example.demo.dto.fee.FeeRequest;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Fee;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #20, #21: phí gửi xe và các khoản thu hộ không đi theo luồng của phí dịch vụ / phí quản lý. */
@ExtendWith(MockitoExtension.class)
class ParkingSystemFeeRulesTest {

    @Mock private FeeService feeServiceMock;
    @Mock private FeeRepository feeRepository;
    @Mock private BillRepository billRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private BillService billService;

    private BillGenerationService billGenerationService;
    private FeeService feeService;
    private Fee parkingFee;

    @BeforeEach
    void setUp() {
        billGenerationService = new BillGenerationService(feeServiceMock, feeRepository, billRepository,
                apartmentRepository, billService);
        billGenerationService.clock = Clock.fixed(
                LocalDate.of(2026, 12, 12).atStartOfDay(ZoneId.systemDefault()).toInstant(), ZoneId.systemDefault());
        feeService = new FeeService(feeRepository, billRepository, paymentRepository);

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
    void sharedGenerateButtonRefusesParkingFee() {
        when(feeServiceMock.getById(12L)).thenReturn(parkingFee);

        assertThatThrownBy(() -> billGenerationService.generate(12L, "2026-12"))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("hãy tạo ở màn Phương tiện");
        verifyNoInteractions(billService);
    }

    @Test
    void moveInBillsNeverIncludeParking() {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber("A0001");
        apartment.setStatus(ApartmentStatus.RENT);
        apartment.setArea(40.0);
        when(feeRepository.findBySystemFee(any())).thenReturn(Optional.empty());

        billGenerationService.createMoveInBills(apartment);

        verify(feeRepository).findBySystemFee(SystemFee.SERVICE);
        verify(feeRepository).findBySystemFee(SystemFee.MANAGEMENT);
        verify(feeRepository, never()).findBySystemFee(SystemFee.PARKING);
        verify(feeRepository, never()).findBySystemFee(SystemFee.ELECTRICITY);
        verify(feeRepository, never()).findBySystemFee(SystemFee.WATER);
        verify(feeRepository, never()).findBySystemFee(SystemFee.INTERNET);
    }

    /** Issue #21: khoản thu hộ cũng không tạo bằng nút chung và không đổi được đơn giá. */
    @Test
    void utilityFeeHasItsOwnScreen() {
        Fee electricity = new Fee();
        electricity.setId(20L);
        electricity.setName("Tiền điện (thu hộ)");
        electricity.setSystemFee(SystemFee.ELECTRICITY);
        electricity.setFeeType(FeeType.MANDATORY);
        electricity.setCalculationMethod(CalculationMethod.FIXED);
        electricity.setCycle(FeeCycle.MONTHLY);
        electricity.setDueDayOfMonth(10);
        electricity.setActive(true);
        when(feeServiceMock.getById(20L)).thenReturn(electricity);
        when(feeRepository.findById(20L)).thenReturn(Optional.of(electricity));

        assertThatThrownBy(() -> billGenerationService.generate(20L, "2026-12"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn \"Tiền điện (thu hộ)\" không tạo ở đây: "
                        + "số tiền mỗi căn khác nhau, hãy nhập ở màn Thu hộ điện, nước, internet");
        FeeRequest request = shapeOf(electricity);
        request.setUnitPrice(3_000L);
        assertThatThrownBy(() -> feeService.update(20L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("số tiền nhập theo từng căn ở màn Thu hộ");
    }

    @Test
    void parkingFeeCanBeDeactivatedWithUnchangedShape() {
        when(feeRepository.findById(12L)).thenReturn(Optional.of(parkingFee));
        when(feeRepository.save(any(Fee.class))).thenAnswer(inv -> inv.getArgument(0));
        FeeRequest request = shapeOf(parkingFee);
        request.setActive(false);

        Fee saved = feeService.update(12L, request);

        assertThat(saved.isActive()).isFalse();
        assertThat(saved.getUnitPrice()).isNull();
        assertThat(saved.getSystemFee()).isEqualTo(SystemFee.PARKING);
    }

    @Test
    void parkingFeePriceOrMethodCannotBeChanged() {
        when(feeRepository.findById(12L)).thenReturn(Optional.of(parkingFee));
        FeeRequest request = shapeOf(parkingFee);
        request.setUnitPrice(50_000L);

        assertThatThrownBy(() -> feeService.update(12L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("đơn giá theo loại xe (xe máy 70.000 đ, ô tô 1.200.000 đ)");
        verify(feeRepository, never()).save(any());
    }

    @Test
    void parkingFeeCannotBeDeleted() {
        when(feeRepository.findById(12L)).thenReturn(Optional.of(parkingFee));

        assertThatThrownBy(() -> feeService.delete(12L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Không thể xóa khoản thu hệ thống \"Phí gửi xe\". Nếu không thu nữa, hãy chuyển sang ngừng áp dụng");
    }

    private static FeeRequest shapeOf(Fee fee) {
        FeeRequest request = new FeeRequest();
        request.setName(fee.getName());
        request.setFeeType(fee.getFeeType());
        request.setCalculationMethod(fee.getCalculationMethod());
        request.setUnitPrice(fee.getUnitPrice());
        request.setCycle(fee.getCycle());
        request.setDueDayOfMonth(fee.getDueDayOfMonth());
        request.setDescription("Phí gửi xe hằng tháng");
        return request;
    }
}
