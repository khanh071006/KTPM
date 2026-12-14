package com.example.demo.controller;

import com.example.demo.dto.contribution.ContributionResponse;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.service.ContributionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ContributionControllerTest {

    @Mock
    private ContributionService contributionService;

    private MockMvc mockMvc;

    private static final UsernamePasswordAuthenticationToken ADMIN =
            new UsernamePasswordAuthenticationToken("admin", null);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new ContributionController(contributionService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void recordReturns201AndUsesLoggedInAdmin() throws Exception {
        when(contributionService.record(any(), eq("admin"))).thenReturn(new ContributionResponse(1L, 2L,
                "Quỹ vì người nghèo 2026", "A0001", "Trần Thị B", 200_000.0, LocalDate.of(2026, 12, 10), "admin",
                null, LocalDateTime.now()));

        mockMvc.perform(post("/api/admin/contributions").principal(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeId":2,"apartmentNumber":"A0001","payerName":"Trần Thị B","amount":200000,"paidDate":"2026-12-10"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.feeName").value("Quỹ vì người nghèo 2026"))
                .andExpect(jsonPath("$.collectedBy").value("admin"));
    }

    @Test
    void missingFieldsReturnVietnameseErrors() throws Exception {
        mockMvc.perform(post("/api/admin/contributions").principal(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeId":2,"apartmentNumber":"","payerName":"","amount":-5,"paidDate":"2999-01-01"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.apartmentNumber").value("Vui lòng chọn căn hộ"))
                .andExpect(jsonPath("$.errors.payerName").value("Vui lòng nhập tên người góp"))
                .andExpect(jsonPath("$.errors.amount").value("Số tiền phải lớn hơn 0"))
                .andExpect(jsonPath("$.errors.paidDate").value("Ngày góp không được sau hôm nay"));
        verifyNoInteractions(contributionService);
    }

    @Test
    void businessErrorReturns400() throws Exception {
        when(contributionService.record(any(), any())).thenThrow(new BusinessException("Đợt đóng góp đã ngừng áp dụng"));

        mockMvc.perform(post("/api/admin/contributions").principal(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeId":2,"apartmentNumber":"A0001","payerName":"B","amount":1000,"paidDate":"2026-12-10"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Đợt đóng góp đã ngừng áp dụng"));
    }

    @Test
    void cancelReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/contributions/5"))
                .andExpect(status().isNoContent());
        verify(contributionService).cancel(5L);
    }

    @Test
    void fractionalAmountIsRejected() throws Exception {
        mockMvc.perform(post("/api/admin/contributions").principal(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"feeId":2,"apartmentNumber":"A0001","payerName":"B","amount":0.4,"paidDate":"2026-12-10"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("Số tiền phải là số nguyên (đồng)"));
        verifyNoInteractions(contributionService);
    }
}
