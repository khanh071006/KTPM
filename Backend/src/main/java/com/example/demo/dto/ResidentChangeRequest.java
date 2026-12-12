package com.example.demo.dto;

import com.example.demo.enums.ResidentChangeType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

@Data
public class ResidentChangeRequest {

    @NotNull(message = "Vui lòng chọn cư dân")
    private Long residentId;

    @NotBlank(message = "Vui lòng nhập mã căn hộ")
    private String apartmentNumber;

    @NotNull(message = "Vui lòng chọn loại biến đổi")
    private ResidentChangeType changeType;

    @NotNull(message = "Vui lòng chọn ngày bắt đầu")
    private LocalDate startDate;

    private LocalDate endDate;

    @Size(max = 500, message = "Lý do không được vượt quá 500 ký tự")
    private String reason;
}