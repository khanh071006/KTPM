package com.example.demo.controller;

import com.example.demo.dto.fee.FeeConfigResponse;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.service.FeeService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class FeeConfigControllerTest {

    @Mock
    private FeeService feeService;

    private MockMvc mockMvc;

    private static final FeeConfigResponse CONFIG =
            new FeeConfigResponse(1L, 10_000L, 2L, 7_000L, 2_500L, 16_500L, 7_000L);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FeeConfigController(feeService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void getReturnsCurrentPricesAndLimits() throws Exception {
        when(feeService.getConfig()).thenReturn(CONFIG);

        mockMvc.perform(get("/api/admin/fee-config"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.serviceFeePerM2").value(10000))
                .andExpect(jsonPath("$.managementFeePerM2").value(7000))
                .andExpect(jsonPath("$.serviceFeeMin").value(2500))
                .andExpect(jsonPath("$.serviceFeeMax").value(16500))
                .andExpect(jsonPath("$.managementFeeMin").value(7000));
    }

    @Test
    void missingPriceReturnsFieldError() throws Exception {
        mockMvc.perform(put("/api/admin/fee-config").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceFeePerM2\":10000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.managementFeePerM2").value("Vui lòng nhập đơn giá phí quản lý"));
        verify(feeService, never()).updateConfig(any());
    }

    @Test
    void priceOutOfRangeReturns400WithMessage() throws Exception {
        when(feeService.updateConfig(any()))
                .thenThrow(new BusinessException("Đơn giá phí quản lý tối thiểu 7.000 đ/m²/tháng"));

        mockMvc.perform(put("/api/admin/fee-config").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceFeePerM2\":10000,\"managementFeePerM2\":1000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Đơn giá phí quản lý tối thiểu 7.000 đ/m²/tháng"));
    }
}
