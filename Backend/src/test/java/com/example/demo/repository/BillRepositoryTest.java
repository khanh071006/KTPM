package com.example.demo.repository;

import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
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

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Khóa UNIQUE(fee_id, billing_period, apartment_number) chặn tạo trùng hóa đơn ở mức CSDL. */
@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
class BillRepositoryTest {

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private FeeRepository feeRepository;

    private Long feeId;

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
    }

    private static Bill bill(Long feeId, String period, String apartment) {
        Bill bill = new Bill();
        bill.setFeeId(feeId);
        bill.setBillingPeriod(period);
        bill.setApartmentNumber(apartment);
        bill.setBillType(BillType.SERVICE_COST);
        bill.setAmount(700_000.0);
        bill.setStatus(BillStatus.UNPAID);
        return bill;
    }

    @Test
    void duplicateFeePeriodApartmentIsRejected() {
        billRepository.saveAndFlush(bill(feeId, "2026-12", "A0001"));

        assertThatThrownBy(() -> billRepository.saveAndFlush(bill(feeId, "2026-12", "A0001")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void sameApartmentInAnotherPeriodIsAllowed() {
        billRepository.saveAndFlush(bill(feeId, "2026-12", "A0001"));
        billRepository.saveAndFlush(bill(feeId, "2027-01", "A0001"));

        assertThat(billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(feeId, "2026-12")).containsExactly("A0001");
        assertThat(billRepository.existsByFeeIdAndBillingPeriodAndApartmentNumber(feeId, "2027-01", "A0001")).isTrue();
        assertThat(billRepository.existsByFeeId(feeId)).isTrue();
    }

    @Test
    void legacyBillsWithoutFeeAreNotBlocked() {
        billRepository.saveAndFlush(bill(null, null, "A0001"));
        billRepository.saveAndFlush(bill(null, null, "A0001"));

        assertThat(billRepository.count()).isEqualTo(2);
    }
}
