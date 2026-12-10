package com.example.demo.entity;

import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Khoản thu của chung cư (phí dịch vụ, phí quản lý, quỹ đóng góp...).
 * Xem docs/thiet-ke-csdl.md, mục 3.1.
 */
@Entity
@Table(name = "fees")
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Fee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = "fee_type", nullable = false, length = 20)
    private FeeType feeType;

    @Enumerated(EnumType.STRING)
    @Column(name = "calculation_method", nullable = false, length = 20)
    private CalculationMethod calculationMethod;

    /** Đơn giá (đ/m² hoặc đ/hộ mỗi kỳ); null khi hộ tự nhập số tiền. */
    @Column(name = "unit_price")
    private Long unitPrice;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private FeeCycle cycle;

    /** Hạn nộp hằng tháng (ngày 1–28 của tháng thuộc kỳ). */
    @Column(name = "due_day_of_month")
    private Integer dueDayOfMonth;

    @Column(name = "start_date")
    private LocalDate startDate;

    /** Hạn nộp của khoản thu một đợt, hoặc ngày kết thúc đợt đóng góp. */
    @Column(name = "end_date")
    private LocalDate endDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "system_fee", unique = true, length = 20)
    private SystemFee systemFee;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public boolean isMandatory() {
        return feeType == FeeType.MANDATORY;
    }
}
