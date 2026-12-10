package com.example.demo.repository;

import com.example.demo.entity.Fee;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Chạy trên H2 (CSDL trong bộ nhớ) để kiểm tra ánh xạ bảng fees và câu truy vấn tìm kiếm. */
@DataJpaTest(properties = "spring.jpa.database-platform=org.hibernate.dialect.H2Dialect")
class FeeRepositoryTest {

    @Autowired
    private FeeRepository feeRepository;

    @BeforeEach
    void setUp() {
        feeRepository.save(fee("Phí vệ sinh", FeeType.MANDATORY, "Thu hằng tháng", true));
        feeRepository.save(fee("Quỹ vì người nghèo", FeeType.VOLUNTARY, "Đợt 1 năm 2026", true));
        feeRepository.save(fee("Phí sửa thang máy", FeeType.MANDATORY, "Đã ngừng", false));
    }

    @Test
    void searchWithoutFiltersReturnsAll() {
        assertThat(feeRepository.search(null, null, null)).hasSize(3);
    }

    @Test
    void searchMatchesNameOrDescriptionIgnoringCase() {
        assertThat(names(feeRepository.search("QUỸ", null, null))).containsExactly("Quỹ vì người nghèo");
        assertThat(names(feeRepository.search("hằng tháng", null, null))).containsExactly("Phí vệ sinh");
    }

    @Test
    void searchFiltersByTypeAndActive() {
        assertThat(names(feeRepository.search(null, FeeType.MANDATORY, true))).containsExactly("Phí vệ sinh");
        assertThat(names(feeRepository.search("phí", FeeType.MANDATORY, null)))
                .containsExactlyInAnyOrder("Phí vệ sinh", "Phí sửa thang máy");
    }

    @Test
    void nameExistenceCheckIgnoresCase() {
        Long id = feeRepository.search("vệ sinh", null, null).get(0).getId();
        assertThat(feeRepository.existsByNameIgnoreCase("PHÍ VỆ SINH")).isTrue();
        assertThat(feeRepository.existsByNameIgnoreCaseAndIdNot("phí vệ sinh", id)).isFalse();
    }

    private static Fee fee(String name, FeeType type, String description, boolean active) {
        Fee fee = new Fee();
        fee.setName(name);
        fee.setFeeType(type);
        fee.setCalculationMethod(type == FeeType.MANDATORY ? CalculationMethod.FIXED : CalculationMethod.FREE_AMOUNT);
        fee.setUnitPrice(type == FeeType.MANDATORY ? 50_000L : null);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setDueDayOfMonth(15);
        fee.setDescription(description);
        fee.setActive(active);
        return fee;
    }

    private static List<String> names(List<Fee> fees) {
        return fees.stream().map(Fee::getName).toList();
    }
}
