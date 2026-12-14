package com.example.demo.dto.payment;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Form ghi nhận hộ nộp tiền cho một hóa đơn khoản thu bắt buộc. */
@Getter
@Setter
@NoArgsConstructor
public class PaymentRequest {

    @NotNull(message = "Vui lòng chọn hóa đơn cần thu")
    private Long billId;

    @NotBlank(message = "Vui lòng nhập tên người nộp")
    @Size(max = 255, message = "Tên người nộp tối đa 255 ký tự")
    private String payerName;

    @NotNull(message = "Vui lòng nhập ngày nộp")
    @PastOrPresent(message = "Ngày nộp không được sau hôm nay")
    private LocalDate paidDate;

    @NotNull(message = "Vui lòng nhập số tiền")
    @Positive(message = "Số tiền phải lớn hơn 0")
    @Digits(integer = 15, fraction = 0, message = "Số tiền phải là số nguyên (đồng)")
    private Double amount;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;

    /** CASH hoặc TRANSFER; bỏ trống = CASH. */
    @Pattern(regexp = "CASH|TRANSFER", message = "Hình thức nộp không hợp lệ")
    private String method;
}
