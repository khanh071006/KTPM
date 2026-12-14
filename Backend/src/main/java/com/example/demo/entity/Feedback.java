package com.example.demo.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

/** Phản ánh / yêu cầu của cư dân gửi Ban quản lý (sửa chữa, khiếu nại, góp ý, thắc mắc phí...). */
@Entity
@Table(name = "feedbacks")
@Getter
@Setter
@NoArgsConstructor
public class Feedback {

    public static final java.util.List<String> CATEGORIES = java.util.List.of("REPAIR", "COMPLAINT", "SUGGESTION", "FEE", "OTHER");
    public static final java.util.List<String> STATUSES = java.util.List.of("NEW", "IN_PROGRESS", "RESOLVED", "REJECTED");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Tài khoản gửi (tên đăng nhập). */
    @Column(nullable = false, length = 100)
    private String username;

    @Column(name = "resident_id")
    private Long residentId;

    @Column(name = "resident_name", length = 255)
    private String residentName;

    @Column(name = "apartment_number", nullable = false, length = 50)
    private String apartmentNumber;

    /** REPAIR, COMPLAINT, SUGGESTION, FEE, OTHER. */
    @Column(nullable = false, length = 20)
    private String category;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(nullable = false, length = 2000)
    private String content;

    /** NEW, IN_PROGRESS, RESOLVED, REJECTED. */
    @Column(nullable = false, length = 20)
    private String status = "NEW";

    @Column(length = 2000)
    private String reply;

    @Column(name = "replied_by", length = 100)
    private String repliedBy;

    @Column(name = "replied_at")
    private LocalDateTime repliedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
