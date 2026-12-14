package com.example.demo.entity;

import com.example.demo.enums.VehicleType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.time.LocalDateTime;

/** Phương tiện của một hộ gửi tại chung cư (issue #20). Phí gửi xe tính theo số xe mỗi loại. */
@Entity
@Table(name = "vehicles")
@Getter
@Setter
@NoArgsConstructor
@ToString
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Biển số đã chuẩn hóa: viết hoa, bỏ khoảng trắng. Mỗi biển số chỉ đăng ký một lần. */
    @Column(name = "license_plate", nullable = false, unique = true, length = 20)
    private String licensePlate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private VehicleType type;

    /** Mã căn hộ đúng như trong bảng apartments (giống bills.apartment_number). */
    @Column(name = "apartment_number", nullable = false, length = 50)
    private String apartmentNumber;

    @Column(length = 255)
    private String note;

    /** Số thẻ gửi xe do nhà xe cấp; mỗi thẻ chỉ gắn một xe. Null = chưa cấp thẻ. */
    @Column(name = "card_number", unique = true, length = 20)
    private String cardNumber;

    /** Khu đỗ, ví dụ B1, B2 (tầng hầm). Null = chưa xếp chỗ. */
    @Column(name = "parking_zone", length = 20)
    private String parkingZone;

    /** Vị trí trong khu, ví dụ 015. Một vị trí trong một khu chỉ có một xe. */
    @Column(name = "parking_slot", length = 20)
    private String parkingSlot;

    /** Tên chủ xe (người trong hộ đứng tên đăng ký). */
    @Column(name = "owner_name", length = 100)
    private String ownerName;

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
}
