package com.example.demo.dto.vehicle;

import com.example.demo.enums.VehicleType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** Thêm / sửa phương tiện. Biển số và mã căn được chuẩn hóa ở VehicleService. */
@Getter
@Setter
@NoArgsConstructor
public class VehicleRequest {

    @NotBlank(message = "Vui lòng nhập biển số")
    @Size(max = 20, message = "Biển số tối đa 20 ký tự")
    private String licensePlate;

    @NotNull(message = "Vui lòng chọn loại xe")
    private VehicleType type;

    @NotBlank(message = "Vui lòng chọn căn hộ")
    private String apartmentNumber;

    @Size(max = 255, message = "Ghi chú tối đa 255 ký tự")
    private String note;

    @Size(max = 20, message = "Số thẻ tối đa 20 ký tự")
    private String cardNumber;

    @Size(max = 20, message = "Khu đỗ tối đa 20 ký tự")
    private String parkingZone;

    @Size(max = 20, message = "Vị trí tối đa 20 ký tự")
    private String parkingSlot;

    @Size(max = 100, message = "Tên chủ xe tối đa 100 ký tự")
    private String ownerName;
}
