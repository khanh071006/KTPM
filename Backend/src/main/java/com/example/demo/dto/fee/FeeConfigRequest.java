package com.example.demo.dto.fee;

import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Form cấu hình đơn giá phí dịch vụ và phí quản lý (đ/m²/tháng). Khoảng giá kiểm tra ở FeeService. */
@Getter
@Setter
@NoArgsConstructor
public class FeeConfigRequest {

    @NotNull(message = "Vui lòng nhập đơn giá phí dịch vụ")
    private Long serviceFeePerM2;

    @NotNull(message = "Vui lòng nhập đơn giá phí quản lý")
    private Long managementFeePerM2;
}
