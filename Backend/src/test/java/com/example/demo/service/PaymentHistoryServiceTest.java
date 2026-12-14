package com.example.demo.service;

import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse;
import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse.BillItem;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #16: lịch sử nộp tiền của một hộ. */
@ExtendWith(MockitoExtension.class)
class PaymentHistoryServiceTest {

    @Mock private ApartmentRepository apartmentRepository;
    @Mock private BillRepository billRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private FeeRepository feeRepository;

    @InjectMocks
    private PaymentHistoryService service;

    @BeforeEach
    void setUp() {
        service.clock = Clock.fixed(LocalDate.of(2026, 12, 11).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
    }

    private static Bill bill(long id, Long feeId, String period, double amount, LocalDate due, BillStatus status) {
        Bill bill = new Bill();
        bill.setId(id);
        bill.setFeeId(feeId);
        bill.setBillingPeriod(period);
        bill.setApartmentNumber("A0001");
        bill.setBillType(BillType.SERVICE_COST);
        bill.setDescription("Hóa đơn " + id);
        bill.setAmount(amount);
        bill.setDueDate(due);
        bill.setStatus(status);
        return bill;
    }

    private static Payment payment(long id, long feeId, Long billId, double amount, LocalDate date, String payer) {
        Payment p = new Payment();
        p.setId(id);
        p.setFeeId(feeId);
        p.setBillId(billId);
        p.setApartmentNumber("A0001");
        p.setAmount(amount);
        p.setPaidDate(date);
        p.setPayerName(payer);
        return p;
    }

    private static Fee fee(long id, String name) {
        Fee fee = new Fee();
        fee.setId(id);
        fee.setName(name);
        return fee;
    }

    @Test
    void historyListsBillsWithStatusAndContributions() {
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(new Apartment());
        when(billRepository.findByApartmentNumberOrderByDueDateDescIdDesc("A0001")).thenReturn(List.of(
                bill(3, 52L, "2027-01", 250_000, LocalDate.of(2027, 1, 10), BillStatus.UNPAID),
                bill(2, 52L, "2026-12", 250_000, LocalDate.of(2026, 12, 10), BillStatus.PAID),
                bill(1, 53L, "2026-11", 175_000, LocalDate.of(2026, 11, 10), BillStatus.UNPAID),
                bill(9, null, null, 500_000, LocalDate.of(2026, 10, 1), BillStatus.PAID)));
        when(paymentRepository.search(null, "A0001", null, null)).thenReturn(List.of(
                payment(20, 52, 2L, 250_000, LocalDate.of(2026, 12, 5), "Nguyễn Văn A"),
                payment(21, 2, null, 100_000, LocalDate.of(2026, 12, 6), "Trần Thị B")));
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee(52, "Phí dịch vụ"), fee(53, "Phí quản lý"),
                fee(2, "Quỹ vì người nghèo 2026")));

        ApartmentPaymentHistoryResponse result = service.history(" A0001 ");

        assertThat(result.apartmentNumber()).isEqualTo("A0001");
        assertThat(result.bills()).extracting(BillItem::status).containsExactly("UNPAID", "PAID", "OVERDUE", "PAID");
        assertThat(result.bills()).extracting(BillItem::statusLabel)
                .containsExactly("Chưa nộp", "Đã nộp", "Quá hạn", "Đã nộp");
        assertThat(result.bills()).extracting(BillItem::feeName)
                .containsExactly("Phí dịch vụ", "Phí dịch vụ", "Phí quản lý", "Hóa đơn 9");

        BillItem paid = result.bills().get(1);
        assertThat(paid.paymentId()).isEqualTo(20L);
        assertThat(paid.paidDate()).isEqualTo(LocalDate.of(2026, 12, 5));
        assertThat(paid.payerName()).isEqualTo("Nguyễn Văn A");
        assertThat(result.bills().get(3).paidDate()).isNull();

        assertThat(result.unpaidCount()).isEqualTo(2);
        assertThat(result.overdueCount()).isEqualTo(1);
        assertThat(result.unpaidAmount()).isEqualTo(425_000L);
        assertThat(result.paidAmount()).isEqualTo(750_000L);
        assertThat(result.contributions()).hasSize(1);
        assertThat(result.contributions().get(0).feeName()).isEqualTo("Quỹ vì người nghèo 2026");
        assertThat(result.contributionAmount()).isEqualTo(100_000L);
    }

    @Test
    void billDueTodayIsNotOverdue() {
        when(apartmentRepository.findByApartmentNumber("A0001")).thenReturn(new Apartment());
        when(billRepository.findByApartmentNumberOrderByDueDateDescIdDesc("A0001")).thenReturn(List.of(
                bill(1, 52L, "2026-12", 250_000, LocalDate.of(2026, 12, 11), BillStatus.UNPAID)));
        when(paymentRepository.search(null, "A0001", null, null)).thenReturn(List.of());
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee(52, "Phí dịch vụ")));

        assertThat(service.history("A0001").bills().get(0).status()).isEqualTo("UNPAID");
    }

    @Test
    void emptyHistoryForApartmentWithoutBills() {
        when(apartmentRepository.findByApartmentNumber("A0002")).thenReturn(new Apartment());
        when(billRepository.findByApartmentNumberOrderByDueDateDescIdDesc("A0002")).thenReturn(List.of());
        when(paymentRepository.search(null, "A0002", null, null)).thenReturn(List.of());

        ApartmentPaymentHistoryResponse result = service.history("A0002");

        assertThat(result.bills()).isEmpty();
        assertThat(result.contributions()).isEmpty();
        assertThat(result.unpaidAmount()).isZero();
    }

    @Test
    void unknownApartmentReturns404() {
        assertThatThrownBy(() -> service.history("Z9999"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessage("Không tìm thấy căn hộ Z9999");
        verifyNoInteractions(billRepository, paymentRepository);
    }
}
