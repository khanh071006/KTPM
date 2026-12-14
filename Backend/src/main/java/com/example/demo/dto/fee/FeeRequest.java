package com.example.demo.dto.fee;

import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import jakarta.validation.constraints.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Dữ liệu form thêm / sửa khoản thu. Các ràng buộc liên quan nhiều trường kiểm tra ở FeeService. */
@Getter
@Setter
@NoArgsConstructor
public class FeeRequest {

    @NotBlank(message = "Tên khoản thu không được để trống")
    @Size(max = 255, message = "Tên khoản thu tối đa 255 ký tự")
    private String name;

    @NotNull(message = "Vui lòng chọn loại khoản thu (bắt buộc / tự nguyện)")
    private FeeType feeType;

    @NotNull(message = "Vui lòng chọn cách tính")
    private CalculationMethod calculationMethod;

    @Positive(message = "Đơn giá phải lớn hơn 0")
    private Long unitPrice;

    @NotNull(message = "Vui lòng chọn kỳ thu")
    private FeeCycle cycle;

    @Min(value = 1, message = "Ngày hạn nộp phải từ 1 đến 28")
    @Max(value = 28, message = "Ngày hạn nộp phải từ 1 đến 28")
    private Integer dueDayOfMonth;

    private LocalDate startDate;

    private LocalDate endDate;

    @Size(max = 1000, message = "Mô tả tối đa 1000 ký tự")
    private String description;

    /** Null khi tạo mới = đang áp dụng. */
    private Boolean active;
}
