package com.example.demo.repository;

import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** UNIQUE bill_id: một hóa đơn chỉ được nộp một lần; lọc lịch sử nộp tiền. */
@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
class PaymentRepositoryTest {

    @Autowired private PaymentRepository paymentRepository;
    @Autowired private BillRepository billRepository;
    @Autowired private FeeRepository feeRepository;

    private Long feeId;
    private Long billId;

    @BeforeEach
    void setUp() {
        Fee fee = new Fee();
        fee.setName("Phí dịch vụ");
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(CalculationMethod.PER_M2);
        fee.setUnitPrice(10_000L);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setDueDayOfMonth(10);
        fee.setActive(true);
        feeId = feeRepository.save(fee).getId();

        Bill bill = new Bill();
        bill.setFeeId(feeId);
        bill.setBillingPeriod("2026-12");
        bill.setApartmentNumber("A0001");
        bill.setBillType(BillType.SERVICE_COST);
        bill.setAmount(250_000.0);
        bill.setStatus(BillStatus.UNPAID);
        billId = billRepository.save(bill).getId();
    }

    private Payment payment(Long billId, String apartment, LocalDate paidDate) {
        Payment p = new Payment();
        p.setFeeId(feeId);
        p.setBillId(billId);
        p.setApartmentNumber(apartment);
        p.setPayerName("Nguyễn Văn A");
        p.setAmount(250_000.0);
        p.setPaidDate(paidDate);
        p.setCollectedBy("admin");
        return p;
    }

    @Test
    void secondPaymentForSameBillIsRejected() {
        paymentRepository.saveAndFlush(payment(billId, "A0001", LocalDate.of(2026, 12, 5)));

        assertThatThrownBy(() -> paymentRepository.saveAndFlush(payment(billId, "A0001", LocalDate.of(2026, 12, 6))))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void contributionsWithoutBillAreAllowedManyTimes() {
        paymentRepository.saveAndFlush(payment(null, "A0001", LocalDate.of(2026, 12, 5)));
        paymentRepository.saveAndFlush(payment(null, "A0001", LocalDate.of(2026, 12, 6)));

        assertThat(paymentRepository.count()).isEqualTo(2);
    }

    @Test
    void searchFiltersByApartmentAndDate() {
        paymentRepository.saveAndFlush(payment(billId, "A0001", LocalDate.of(2026, 12, 5)));
        paymentRepository.saveAndFlush(payment(null, "A0002", LocalDate.of(2026, 11, 20)));

        assertThat(paymentRepository.search(feeId, null, null, null)).hasSize(2);
        assertThat(paymentRepository.search(null, "A0002", null, null)).extracting(Payment::getApartmentNumber)
                .containsExactly("A0002");
        assertThat(paymentRepository.search(null, null, LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31)))
                .extracting(Payment::getPaidDate).containsExactly(LocalDate.of(2026, 12, 5));
        assertThat(paymentRepository.findByBillId(billId)).isPresent();
        assertThat(paymentRepository.existsByFeeId(feeId)).isTrue();
    }

    @Test
    void contributionQueriesIgnoreBillPayments() {
        paymentRepository.saveAndFlush(payment(billId, "A0001", LocalDate.of(2026, 12, 5)));
        Payment c1 = payment(null, "A0001", LocalDate.of(2026, 12, 6));
        c1.setAmount(100_000.0);
        Payment c2 = payment(null, "A0001", LocalDate.of(2026, 12, 7));
        c2.setAmount(50_000.0);
        Payment c3 = payment(null, "A0002", LocalDate.of(2026, 12, 8));
        c3.setAmount(30_000.0);
        paymentRepository.saveAllAndFlush(java.util.List.of(c1, c2, c3));

        assertThat(paymentRepository.searchContributions(feeId, null, null, null))
                .extracting(Payment::getPaidDate)
                .containsExactly(LocalDate.of(2026, 12, 8), LocalDate.of(2026, 12, 7), LocalDate.of(2026, 12, 6));
        assertThat(paymentRepository.searchContributions(null, "A0002", null, null)).hasSize(1);

        var totals = paymentRepository.contributionTotals();
        assertThat(totals).hasSize(1);
        assertThat(totals.get(0).getFeeId()).isEqualTo(feeId);
        assertThat(totals.get(0).getTotalAmount()).isEqualTo(180_000.0);
        assertThat(totals.get(0).getContributionCount()).isEqualTo(3);
        assertThat(totals.get(0).getHouseholdCount()).isEqualTo(2);
    }
}
