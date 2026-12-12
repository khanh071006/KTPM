package com.example.demo.dto.contribution;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDate;

/** Form ghi nhận một hộ đóng góp cho một đợt đóng góp tự nguyện (không có hóa đơn). */
@Getter
@Setter
@NoArgsConstructor
public class ContributionRequest {

    @NotNull(message = "Vui lòng chọn đợt đóng góp")
    private Long feeId;

    @NotBlank(message = "Vui lòng chọn căn hộ")
    private String apartmentNumber;

    @NotBlank(message = "Vui lòng nhập tên người góp")
    @Size(max = 255, message = "Tên người góp tối đa 255 ký tự")
    private String payerName;

    @NotNull(message = "Vui lòng nhập số tiền")
    @Positive(message = "Số tiền phải lớn hơn 0")
    @Digits(integer = 15, fraction = 0, message = "Số tiền phải là số nguyên (đồng)")
    private Double amount;

    @NotNull(message = "Vui lòng nhập ngày góp")
    @PastOrPresent(message = "Ngày góp không được sau hôm nay")
    private LocalDate paidDate;

    @Size(max = 500, message = "Ghi chú tối đa 500 ký tự")
    private String note;
}
