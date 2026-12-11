package com.example.demo.dto;

import com.example.demo.enums.ResidentStatus;
import com.example.demo.validation.ApartmentsExists;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.util.Set;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ResidentDTO {
    private String fullName;
    private Long age;
    private String phone;
    private String gender;

    @Past(message = "Ngày sinh phải nhỏ hơn ngày hiện tại")
    private LocalDate dateOfBirth;

    @Pattern(regexp = "^(\\d{9}|\\d{12})?$", message = "Số CCCD phải gồm 9 hoặc 12 chữ số")
    private String citizenId;

    private Boolean householdHead;

    private String relationshipToHead;

    @Pattern(regexp = "^(ADMIN|USER)$", message = "Role must be ADMIN or USER")
    private String role;

    @ApartmentsExists(message = "Apartment không tồn tại trong hệ thống")
    private Set<String> apartmentNumbers;

    private ResidentStatus status;
}
