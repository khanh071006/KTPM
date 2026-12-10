package com.example.demo.dto.bill;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Yêu cầu tạo hóa đơn hàng loạt. period dạng yyyy-MM; khoản thu một đợt thì không cần. */
@Getter
@Setter
@NoArgsConstructor
public class BillGenerationRequest {

    private String period;
}
