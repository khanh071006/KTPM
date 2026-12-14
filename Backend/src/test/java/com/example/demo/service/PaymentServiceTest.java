package com.example.demo.service;

import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/** Issue #10: ghi nhận nộp tiền, khoản bắt buộc nộp đủ một lần. */
@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private BillRepository billRepository;
    @Mock private FeeRepository feeRepository;

    @InjectMocks
    private PaymentService service;

    private Bill bill;
    private PaymentRequest request;

    @BeforeEach
    void setUp() {
        bill = new Bill();
        bill.setId(10L);
        bill.setFeeId(52L);
        bill.setBillingPeriod("2026-12");
        bill.setApartmentNumber("A0001");
        bill.setBillType(BillType.SERVICE_COST);
        bill.setAmount(250_000.0);
        bill.setStatus(BillStatus.UNPAID);
        bill.setCreatedAt(LocalDateTime.of(2026, 12, 10, 8, 0));

        request = new PaymentRequest();
        request.setBillId(10L);
        request.setPayerName("  Nguyễn Văn A ");
        request.setPaidDate(LocalDate.of(2026, 12, 5));
        request.setAmount(250_000.0);
        request.setNote("  ");
    }

    private static Fee fee(long id, String name) {
        Fee fee = new Fee();
        fee.setId(id);
        fee.setName(name);
        return fee;
    }

    @Test
    void recordSavesPaymentAndMarksBillPaid() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        when(paymentRepository.save(any(Payment.class))).thenAnswer(inv -> {
            Payment p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee(52L, "Phí dịch vụ")));

        PaymentResponse result = service.record(request, "admin");

        ArgumentCaptor<Payment> saved = ArgumentCaptor.forClass(Payment.class);
        verify(paymentRepository).save(saved.capture());
        Payment payment = saved.getValue();
        assertThat(payment.getFeeId()).isEqualTo(52L);
        assertThat(payment.getBillId()).isEqualTo(10L);
        assertThat(payment.getApartmentNumber()).isEqualTo("A0001");
        assertThat(payment.getPayerName()).isEqualTo("Nguyễn Văn A");
        assertThat(payment.getCollectedBy()).isEqualTo("admin");
        assertThat(payment.getNote()).isNull();

        assertThat(bill.getStatus()).isEqualTo(BillStatus.PAID);
        verify(billRepository).save(bill);
        assertThat(result.feeName()).isEqualTo("Phí dịch vụ");
        assertThat(result.billingPeriod()).isEqualTo("2026-12");
        assertThat(result.paidDate()).isEqualTo(LocalDate.of(2026, 12, 5));
    }

    @Test
    void pendingTransferBlocksCashCollection() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        bill.setTransferReportedAt(java.time.LocalDateTime.now());
        assertThatThrownBy(() -> service.record(request, "thungan"))
                .isInstanceOf(BusinessException.class).hasMessageContaining("chờ xác nhận");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void amountMustEqualBillAmount() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        request.setAmount(200_000.0);

        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Số tiền nộp phải bằng số tiền hóa đơn: 250.000 đ");
        verify(paymentRepository, never()).save(any());
        assertThat(bill.getStatus()).isEqualTo(BillStatus.UNPAID);
    }

    @Test
    void cannotPayTwiceForSameBill() {
        Payment paid = new Payment();
        paid.setPaidDate(LocalDate.of(2026, 12, 3));
        paid.setPayerName("Trần Thị B");
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.of(paid));

        assertThatThrownBy(() -> service.record(request, "admin"))
                .hasMessage("Hóa đơn đã được nộp ngày 03/12/2026 (người nộp: Trần Thị B), không thể nộp lần hai");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void billAlreadyPaidElsewhereIsRejected() {
        bill.setStatus(BillStatus.PAID);
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.record(request, "admin")).hasMessageContaining("Đã nộp");
    }

    @Test
    void legacyBillWithoutFeeIsRejected() {
        bill.setFeeId(null);
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));

        assertThatThrownBy(() -> service.record(request, "admin")).hasMessageContaining("không thuộc khoản thu nào");
    }

    @Test
    void unknownBillIsNotFound() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.record(request, "admin")).isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    void cancelDeletesPaymentAndReopensBill() {
        bill.setStatus(BillStatus.PAID);
        Payment payment = new Payment();
        payment.setId(1L);
        payment.setBillId(10L);
        when(paymentRepository.findById(1L)).thenReturn(Optional.of(payment));
        when(billRepository.findById(10L)).thenReturn(Optional.of(bill));

        service.cancel(1L);

        assertThat(bill.getStatus()).isEqualTo(BillStatus.UNPAID);
        verify(billRepository).save(bill);
        verify(paymentRepository).delete(payment);
    }

    @Test
    void searchRejectsInvertedDateRange() {
        assertThatThrownBy(() -> service.search(null, null, LocalDate.of(2026, 12, 10), LocalDate.of(2026, 12, 1)))
                .hasMessage("Ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
    }

    @Test
    void recordRejectsPaidDateBeforeBillingPeriod() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        request.setPaidDate(LocalDate.of(1900, 1, 1));

        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ngày nộp không được trước ngày 01/12/2026 (ngày đầu kỳ thu của hóa đơn)");
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void recordAcceptsFirstDayOfBillingPeriod() {
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee(52L, "Phí dịch vụ")));
        request.setPaidDate(LocalDate.of(2026, 12, 1));

        service.record(request, "admin");

        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void oneTimeBillUsesCreationDateAsEarliestPaidDate() {
        bill.setBillingPeriod("ONCE");
        bill.setCreatedAt(LocalDateTime.of(2026, 12, 8, 9, 30));
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        request.setPaidDate(LocalDate.of(2026, 12, 7));

        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ngày nộp không được trước ngày 08/12/2026 (ngày lập hóa đơn)");
    }

    @Test
    void billCreatedBeforeItsPeriodCanBePaidFromCreationDate() {
        bill.setBillingPeriod("2027-01");
        bill.setCreatedAt(LocalDateTime.of(2026, 12, 12, 9, 0));
        when(billRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(bill));
        when(paymentRepository.findByBillId(10L)).thenReturn(Optional.empty());
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee(52L, "Phí dịch vụ")));

        request.setPaidDate(LocalDate.of(2026, 12, 11));
        assertThatThrownBy(() -> service.record(request, "admin"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Ngày nộp không được trước ngày 12/12/2026 (ngày lập hóa đơn)");

        request.setPaidDate(LocalDate.of(2026, 12, 12));
        service.record(request, "admin");
        verify(paymentRepository).save(any(Payment.class));
    }

    @Test
    void backfilledBillCanBePaidFromStartOfItsPeriod() {
        bill.setBillingPeriod("2026-10");
        bill.setCreatedAt(LocalDateTime.of(2026, 12, 12, 9, 0));

        assertThat(PaymentService.earliestPaidDate(bill)).isEqualTo(LocalDate.of(2026, 10, 1));
    }
}
