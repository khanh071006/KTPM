package com.example.demo.controller;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.dto.vehicle.VehicleRequest;
import com.example.demo.dto.vehicle.VehicleResponse;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.ParkingBillService;
import com.example.demo.service.VehicleService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Issue #20: API /api/admin/vehicles đúng mẫu đã chốt trong comment của issue. */
@ExtendWith(MockitoExtension.class)
class VehicleControllerTest {

    @Mock private VehicleService vehicleService;
    @Mock private ParkingBillService parkingBillService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new VehicleController(vehicleService, parkingBillService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    @Test
    void createReturns201WithVehicle() throws Exception {
        when(vehicleService.create(any(VehicleRequest.class))).thenReturn(new VehicleResponse(1L, "30A-123.45",
                VehicleType.O_TO, "Ô tô", "A0001", null, LocalDateTime.of(2026, 12, 12, 20, 15), null, null, null, null));

        mockMvc.perform(post("/api/admin/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licensePlate\":\"30a-123.45\",\"type\":\"O_TO\",\"apartmentNumber\":\"a0001\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.licensePlate").value("30A-123.45"))
                .andExpect(jsonPath("$.typeLabel").value("Ô tô"))
                .andExpect(jsonPath("$.apartmentNumber").value("A0001"));
    }

    @Test
    void missingFieldsReturn400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/admin/vehicles").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.licensePlate").value("Vui lòng nhập biển số"))
                .andExpect(jsonPath("$.errors.type").value("Vui lòng chọn loại xe"))
                .andExpect(jsonPath("$.errors.apartmentNumber").value("Vui lòng chọn căn hộ"));
        verifyNoInteractions(vehicleService);
    }

    @Test
    void unknownTypeReturns400() throws Exception {
        mockMvc.perform(post("/api/admin/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licensePlate\":\"30A-123.45\",\"type\":\"XE_DAP\",\"apartmentNumber\":\"A0001\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/api/admin/vehicles").param("type", "XE_DAP"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Giá trị của tham số 'type' không hợp lệ"));
    }

    @Test
    void duplicatePlateReturns400AndRaceReturns409() throws Exception {
        when(vehicleService.create(any(VehicleRequest.class)))
                .thenThrow(new BusinessException("Biển số 30A-123.45 đã được đăng ký cho căn hộ A0002"))
                .thenThrow(new DataIntegrityViolationException("uk_license_plate"));
        String body = "{\"licensePlate\":\"30A-123.45\",\"type\":\"XE_MAY\",\"apartmentNumber\":\"A0001\"}";

        mockMvc.perform(post("/api/admin/vehicles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Biển số 30A-123.45 đã được đăng ký cho căn hộ A0002"));
        mockMvc.perform(post("/api/admin/vehicles").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownApartmentReturns404() throws Exception {
        when(vehicleService.update(eq(3L), any(VehicleRequest.class)))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy căn hộ A999"));

        mockMvc.perform(put("/api/admin/vehicles/3").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"licensePlate\":\"30A-123.45\",\"type\":\"XE_MAY\",\"apartmentNumber\":\"A999\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy căn hộ A999"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/vehicles/3")).andExpect(status().isNoContent());
        verify(vehicleService).delete(3L);
    }

    @Test
    void listPassesFilters() throws Exception {
        when(vehicleService.search("A0001", VehicleType.XE_MAY, "30A")).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/vehicles").param("apartmentNumber", "A0001")
                        .param("type", "XE_MAY").param("keyword", "30A"))
                .andExpect(status().isOk());
    }

    @Test
    void parkingBillsWithoutBodyUsesCurrentMonth() throws Exception {
        when(parkingBillService.generate(isNull())).thenReturn(new BillGenerationResponse(12L, "Phí gửi xe", "2026-12",
                LocalDate.of(2026, 12, 22), 2, 1_410_000L, List.of(), List.of(), "Đã tạo 2 hóa đơn"));

        mockMvc.perform(post("/api/admin/vehicles/parking-bills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.feeName").value("Phí gửi xe"))
                .andExpect(jsonPath("$.totalAmount").value(1410000))
                .andExpect(jsonPath("$.message").value("Đã tạo 2 hóa đơn"));
    }
}
