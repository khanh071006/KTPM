package com.example.demo.dto;

import com.example.demo.enums.ResidentStatus;
import com.example.demo.validation.ApartmentsExists;
import com.example.demo.validation.UniqueEmail;
import com.example.demo.validation.UniqueName;
import com.example.demo.validation.ValidPassword;
import jakarta.validation.constraints.*;
import lombok.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import java.time.LocalDate;
import java.util.Set;


@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@ToString
public class ManualUserDTO {
    @NotBlank(message = "Name is required")
    @UniqueName(message = "Name already exists")
    private String name;

    @Size(min = 8, message = "Password must be at least 8 characters")
    @ValidPassword
    private String password;

    @Pattern(regexp = "^(ADMIN|MANAGER|CASHIER|PARKING|USER)$", message = "Vai trò không hợp lệ")
    private String role;

    @NotBlank(message = "Họ tên không được để trống")
    private String fullName;

    private Long age;
    @NotBlank(message = "Số điện thoại không được để trống")
    @Pattern(regexp = "^\\d{9,11}$", message = "Số điện thoại phải gồm 9 đến 11 chữ số")
    private String phone;

    @NotBlank(message = "Giới tính không được để trống")
    private String gender;

    @NotNull(message = "Ngày sinh không được để trống")
    @Past(message = "Ngày sinh phải nhỏ hơn ngày hiện tại")
    private LocalDate dateOfBirth;

    /** Để trống được với trẻ dưới 14 tuổi; từ 14 tuổi trở lên bắt buộc (kiểm tra trong ResidentService). */
    @Pattern(regexp = "^(\\d{9}|\\d{12})?$", message = "Số CCCD phải gồm 9 hoặc 12 chữ số")
    private String citizenId;

    private Boolean householdHead;

    @NotBlank(message = "Quan hệ với chủ hộ không được để trống")
    private String relationshipToHead;

    @Email(message = "Email should be valid")
    @UniqueEmail(message = "Email already exists")
    private String email;

    @ApartmentsExists(message = "Apartment không tồn tại trong hệ thống")
    private Set<String> apartmentNumbers;

    private ResidentStatus status;
}