package com.example.demo.controller;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.BillGenerationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.util.List;

import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BillGenerationControllerTest {

    @Mock
    private BillGenerationService billGenerationService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new BillGenerationController(billGenerationService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void generateReturnsSummary() throws Exception {
        when(billGenerationService.generate(1L, "2026-12")).thenReturn(new BillGenerationResponse(
                1L, "Phí dịch vụ", "2026-12", LocalDate.of(2026, 12, 10), 2, 1_705_000L,
                List.of("A0003"), List.of(), "Đã tạo 2 hóa đơn, bỏ qua 1 căn hộ đã có hóa đơn kỳ này"));

        mockMvc.perform(post("/api/admin/fees/1/bills").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"2026-12\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.createdCount").value(2))
                .andExpect(jsonPath("$.totalAmount").value(1705000))
                .andExpect(jsonPath("$.existingApartments[0]").value("A0003"))
                .andExpect(jsonPath("$.message").value("Đã tạo 2 hóa đơn, bỏ qua 1 căn hộ đã có hóa đơn kỳ này"));
    }

    @Test
    void oneTimeFeeNeedsNoBody() throws Exception {
        when(billGenerationService.generate(eqLong(7L), isNull())).thenReturn(new BillGenerationResponse(
                7L, "Phí sửa thang máy", "ONCE", LocalDate.of(2027, 1, 31), 1, 200_000L, List.of(), List.of(),
                "Đã tạo 1 hóa đơn"));

        mockMvc.perform(post("/api/admin/fees/7/bills"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.billingPeriod").value("ONCE"));
    }

    @Test
    void businessErrorReturns400() throws Exception {
        when(billGenerationService.generate(1L, "12/2026"))
                .thenThrow(new BusinessException("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12"));

        mockMvc.perform(post("/api/admin/fees/1/bills").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"12/2026\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12"));
    }

    @Test
    void unknownFeeReturns404() throws Exception {
        when(billGenerationService.generate(99L, "2026-12"))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy khoản thu có mã 99"));

        mockMvc.perform(post("/api/admin/fees/99/bills").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"2026-12\"}"))
                .andExpect(status().isNotFound());
    }

    private static Long eqLong(long value) {
        return org.mockito.ArgumentMatchers.eq(value);
    }

    @Test
    void concurrentDuplicateReturns409WithMessage() throws Exception {
        when(billGenerationService.generate(1L, "2026-12"))
                .thenThrow(new org.springframework.dao.DataIntegrityViolationException("uk_bills_fee_period_apartment"));

        mockMvc.perform(post("/api/admin/fees/1/bills").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"period\":\"2026-12\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value(
                        "Hóa đơn kỳ này vừa được tạo bởi thao tác khác, vui lòng tải lại để xem kết quả"));
    }
}
