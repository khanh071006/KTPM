package com.example.demo.controller;

import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.service.StatisticsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A4: kỳ sai hoặc feeId không phải số trả 400 kèm câu tiếng Việt, không còn 500. */
@ExtendWith(MockitoExtension.class)
class StatisticsControllerTest {

    @Mock
    private StatisticsService statisticsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new StatisticsController(statisticsService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void invalidPeriodReturns400() throws Exception {
        when(statisticsService.getOverview("abc", null)).thenThrow(new BusinessException(
                "Kỳ thu không hợp lệ. Định dạng đúng là yyyy-MM (ví dụ: 2026-12) hoặc ONCE."));

        mockMvc.perform(get("/api/admin/statistics/overview").param("period", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value(
                        "Kỳ thu không hợp lệ. Định dạng đúng là yyyy-MM (ví dụ: 2026-12) hoặc ONCE."));
    }

    @Test
    void invalidPeriodOnExportReturns400() throws Exception {
        when(statisticsService.exportExcel(any(), any())).thenThrow(new BusinessException(
                "Tháng trong kỳ thu không hợp lệ (chỉ nhận từ 01 đến 12)."));

        mockMvc.perform(get("/api/admin/statistics/export").param("period", "2026-13"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tháng trong kỳ thu không hợp lệ (chỉ nhận từ 01 đến 12)."));
    }

    @Test
    void nonNumericFeeIdReturns400() throws Exception {
        mockMvc.perform(get("/api/admin/statistics/overview").param("feeId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Giá trị của tham số 'feeId' không hợp lệ"));
        verifyNoInteractions(statisticsService);
    }
}
