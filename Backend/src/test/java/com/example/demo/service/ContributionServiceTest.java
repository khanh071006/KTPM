package com.example.demo.service;

import com.example.demo.dto.contribution.ContributionCampaignResponse;
import com.example.demo.dto.contribution.ContributionRequest;
import com.example.demo.dto.contribution.ContributionResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.PaymentRepository.ContributionTotal;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #15: đợt đóng góp tự nguyện, mỗi lần góp là một khoản nộp không có hóa đơn. */
@ExtendWith(MockitoExtension.class)
class ContributionServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private FeeRepository feeRepository;
    @Mock private ApartmentRepository apartmentRepository;

    @InjectMocks
    private ContributionService service;

    private Fee fund;
    private ContributionRequest request;

    @BeforeEach
    void setUp() {
        service.clock = Clock.fixed(LocalDate.of(2026, 12, 11).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
        fund = fee(2L, "Quỹ vì người nghèo 2026", FeeType.VOLUNTARY,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));

        request = new ContributionRequest();
        request.setFeeId(2L);
        request.setApartmentNumber(" A0001 ");
        request.setPayerName("  Trần Thị B ");
        request.setAmount(200_000.0);
        request.setPaidDate(LocalDate.of(2026, 12, 10));
        request.setNote(" ");
    }

    private static Fee fee(long id, String name, FeeType type, LocalDate start, LocalDate end) {
        Fee fee = new Fee();
        fee.setId(id);
        fee.setName(name);
        fee.setFeeType(type);
        fee.setCalculationMethod(type == FeeType.VOLUNTARY ? CalculationMethod.FREE_AMOUNT : CalculationMethod.FIXED);
        fee.setCycle(FeeCycle.ONE_TIME);
        fee.setStartDate(start);
        fee.setEndDate(end);
        fee.setActive(true);
        return fee;
    }

    private void givenApartment(ApartmentStatus status) {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber("A0001");
        apartment.setStatus(status);
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(apartment);
    }

    @Test
    void recordSavesContributionWithoutBill() {
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));
        givenApartment(ApartmentStatus.OCCUPIED);

        ContributionResponse result = service.record(request, "admin");

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        Payment payment = saved.getValue();
        assertThat(payment.getBillId()).isNull();
        assertThat(payment.getFeeId()).isEqualTo(2L);
        assertThat(payment.getApartmentNumber()).isEqualTo("A0001");
        assertThat(payment.getPayerName()).isEqualTo("Trần Thị B");
        assertThat(payment.getNote()).isNull();
        assertThat(payment.getCollectedBy()).isEqualTo("admin");
        assertThat(result.feeName()).isEqualTo("Quỹ vì người nghèo 2026");
        assertThat(result.amount()).isEqualTo(200_000.0);
    }

    @Test
    void recordStoresApartmentNumberAsInApartmentTable() {
        request.setApartmentNumber(" a0001 ");
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber("A0001");
        apartment.setStatus(ApartmentStatus.OCCUPIED);
        // MySQL so khớp không phân biệt hoa thường nên "a0001" vẫn tìm ra căn A0001
        when(apartmentRepository.findByApartmentNumber("a0001")).thenReturn(apartment);

        ContributionResponse result = service.record(request, "admin");

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        assertThat(saved.getValue().getApartmentNumber()).isEqualTo("A0001");
        assertThat(result.apartmentNumber()).isEqualTo("A0001");
    }

    @Test
    void mandatoryFeeMustBeRecordedByBill() {
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fee(2L, "Phí dịch vụ", FeeType.MANDATORY, null, null)));

        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("\"Phí dịch vụ\" là khoản thu bắt buộc, hãy ghi nhận theo hóa đơn ở màn Thu phí");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void stoppedCampaignRejectsContribution() {
        fund.setActive(false);
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));

        assertThatThrownBy(() -> service.record(request, "admin"))
                .hasMessage("Đợt đóng góp \"Quỹ vì người nghèo 2026\" đã ngừng áp dụng");
    }

    @Test
    void paidDateMustBeWithinCampaign() {
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));

        request.setPaidDate(LocalDate.of(2026, 11, 30));
        assertThatThrownBy(() -> service.record(request, "admin"))
                .hasMessage("Ngày góp phải trong thời gian của đợt (từ 01/12/2026 đến 31/12/2026)");

        fund.setEndDate(LocalDate.of(2026, 12, 5));
        request.setPaidDate(LocalDate.of(2026, 12, 6));
        assertThatThrownBy(() -> service.record(request, "admin"))
                .hasMessage("Đợt đóng góp \"Quỹ vì người nghèo 2026\" đã kết thúc ngày 05/12/2026, ngày góp không được sau ngày này");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void apartmentMustExistAndBeOccupied() {
        when(feeRepository.findById(2L)).thenReturn(Optional.of(fund));
        givenApartment(ApartmentStatus.VACANT);

        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Căn hộ A0001 đang trống, không có hộ để ghi nhận đóng góp");

        request.setApartmentNumber("Z9999");
        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy căn hộ Z9999");
    }

    @Test
    void cancelDeletesContributionButNotBillPayment() {
        Payment contribution = new Payment();
        contribution.setId(5L);
        Payment billPayment = new Payment();
        billPayment.setId(6L);
        billPayment.setBillId(10L);
        when(paymentRepository.findById(5L)).thenReturn(Optional.of(contribution));
        when(paymentRepository.findById(6L)).thenReturn(Optional.of(billPayment));

        service.cancel(5L);
        verify(paymentRepository).delete(contribution);

        assertThatThrownBy(() -> service.cancel(6L)).hasMessage("Đây là phiếu thu của hóa đơn, hãy hủy ở màn Thu phí");
        verify(paymentRepository, never()).delete(billPayment);
    }

    @Test
    void campaignsShowTotalsAndStatus() {
        Fee upcoming = fee(3L, "Quỹ biển đảo", FeeType.VOLUNTARY, LocalDate.of(2027, 1, 1), LocalDate.of(2027, 1, 31));
        Fee ended = fee(4L, "Quỹ khuyến học", FeeType.VOLUNTARY, LocalDate.of(2026, 9, 1), LocalDate.of(2026, 9, 30));
        Fee stopped = fee(5L, "Quỹ cũ", FeeType.VOLUNTARY, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        stopped.setActive(false);
        when(feeRepository.findByFeeTypeOrderByStartDateDescIdDesc(FeeType.VOLUNTARY))
                .thenReturn(List.of(upcoming, fund, stopped, ended));
        when(paymentRepository.contributionTotals()).thenReturn(List.of(total(2L, 700_000.0, 3, 2)));

        List<ContributionCampaignResponse> result = service.campaigns();

        assertThat(result).extracting(ContributionCampaignResponse::status)
                .containsExactly("UPCOMING", "ONGOING", "STOPPED", "ENDED");
        ContributionCampaignResponse poor = result.get(1);
        assertThat(poor.statusLabel()).isEqualTo("Đang diễn ra");
        assertThat(poor.totalAmount()).isEqualTo(700_000L);
        assertThat(poor.contributionCount()).isEqualTo(3);
        assertThat(poor.householdCount()).isEqualTo(2);
        assertThat(result.get(0).totalAmount()).isZero();
        assertThat(result.get(0).householdCount()).isZero();
    }

    @Test
    void searchRejectsReversedDateRange() {
        assertThatThrownBy(() -> service.search(null, null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)))
                .hasMessage("Ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
    }

    private static ContributionTotal total(Long feeId, Double amount, long count, long households) {
        return new ContributionTotal() {
            public Long getFeeId() { return feeId; }
            public Double getTotalAmount() { return amount; }
            public long getContributionCount() { return count; }
            public long getHouseholdCount() { return households; }
        };
    }
}
