package com.example.demo.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * Khoản tiền nộp. Khoản bắt buộc gắn với đúng một hóa đơn (UNIQUE bill_id ⇒ không nộp hai lần);
 * đóng góp tự nguyện (#15) không có hóa đơn (bill_id = NULL).
 */
@Entity
@Table(name = "payments", uniqueConstraints = @UniqueConstraint(name = "uk_payments_bill", columnNames = "bill_id"))
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "fee_id", nullable = false)
    private Long feeId;

    /** Chỉ để Hibernate tạo khóa ngoại; đọc/ghi qua feeId. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "fee_id", insertable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_payments_fee"))
    @JsonIgnore
    @ToString.Exclude
    private Fee fee;

    @Column(name = "bill_id")
    private Long billId;

    /** Chỉ để Hibernate tạo khóa ngoại; đọc/ghi qua billId. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bill_id", insertable = false, updatable = false, foreignKey = @ForeignKey(name = "fk_payments_bill"))
    @JsonIgnore
    @ToString.Exclude
    private Bill bill;

    @Column(name = "apartment_number", nullable = false)
    private String apartmentNumber;

    @Column(name = "payer_name", nullable = false)
    private String payerName;

    @Column(nullable = false)
    private Double amount;

    @Column(name = "paid_date", nullable = false)
    private LocalDate paidDate;

    /** Tài khoản Ban quản trị ghi nhận (lấy từ JWT). */
    @Column(name = "collected_by", nullable = false, length = 100)
    private String collectedBy;

    @Column(length = 500)
    private String note;

    /** Hình thức nộp: CASH (tại quầy) hoặc TRANSFER (chuyển khoản đã được thu ngân xác nhận). Null ở dữ liệu cũ = tại quầy. */
    @Column(length = 20)
    private String method;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
