package com.example.demo.dto.household;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Đổi chủ hộ: chọn thành viên lên làm chủ hộ và quan hệ mới của chủ hộ cũ với chủ hộ mới (VD "Vợ", "Con"). */
@Getter
@Setter
@NoArgsConstructor
public class ChangeHeadRequest {

    @NotNull(message = "Vui lòng chọn thành viên làm chủ hộ mới")
    private Long newHeadId;

    @Size(max = 50, message = "Quan hệ với chủ hộ tối đa 50 ký tự")
    private String oldHeadRelationship;
}
