package com.example.demo.controller;

import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.service.PaymentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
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
class PaymentControllerTest {

    @Mock
    private PaymentService paymentService;

    private MockMvc mockMvc;

    private static final String VALID_BODY = """
            {"billId":10,"payerName":"Nguyễn Văn A","paidDate":"2026-12-05","amount":250000}
            """;

    private static final UsernamePasswordAuthenticationToken ADMIN =
            new UsernamePasswordAuthenticationToken("admin", null);

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PaymentController(paymentService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void recordReturns201AndUsesLoggedInAdmin() throws Exception {
        when(paymentService.record(any(), eq("admin"))).thenReturn(new PaymentResponse(1L, 52L, "Phí dịch vụ", 10L,
                "2026-12", "A0001", "Nguyễn Văn A", 250_000.0, LocalDate.of(2026, 12, 5), "admin", null,
                LocalDateTime.now()));

        mockMvc.perform(post("/api/admin/payments").principal(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.collectedBy").value("admin"));
    }

    @Test
    void invalidFormReturnsFieldErrors() throws Exception {
        String future = LocalDate.now().plusDays(1).toString();
        String body = "{\"payerName\":\" \",\"paidDate\":\"" + future + "\",\"amount\":0}";

        mockMvc.perform(post("/api/admin/payments").principal(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.billId").value("Vui lòng chọn hóa đơn cần thu"))
                .andExpect(jsonPath("$.errors.payerName").value("Vui lòng nhập tên người nộp"))
                .andExpect(jsonPath("$.errors.paidDate").value("Ngày nộp không được sau hôm nay"))
                .andExpect(jsonPath("$.errors.amount").value("Số tiền phải lớn hơn 0"));
        verifyNoInteractions(paymentService);
    }

    @Test
    void businessErrorReturns400() throws Exception {
        when(paymentService.record(any(), any()))
                .thenThrow(new BusinessException("Số tiền nộp phải bằng số tiền hóa đơn: 250.000 đ"));

        mockMvc.perform(post("/api/admin/payments").principal(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Số tiền nộp phải bằng số tiền hóa đơn: 250.000 đ"));
    }

    @Test
    void concurrentDuplicateReturns409() throws Exception {
        when(paymentService.record(any(), any())).thenThrow(new DataIntegrityViolationException("uk_payments_bill"));

        mockMvc.perform(post("/api/admin/payments").principal(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Hóa đơn này vừa được ghi nhận nộp bởi thao tác khác, vui lòng tải lại"));
    }

    @Test
    void cancelReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/payments/1")).andExpect(status().isNoContent());
        verify(paymentService).cancel(1L);
    }

    @Test
    void deadlockReturns409InsteadOf500() throws Exception {
        when(paymentService.record(any(), any()))
                .thenThrow(new org.springframework.dao.CannotAcquireLockException("Deadlock found"));

        mockMvc.perform(post("/api/admin/payments").principal(ADMIN)
                        .contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("Dữ liệu đang được người khác cập nhật, vui lòng tải lại trang và thử lại"));
    }

    @Test
    void fractionalAmountIsRejected() throws Exception {
        mockMvc.perform(post("/api/admin/payments").principal(ADMIN).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"billId":10,"payerName":"Nguyễn Văn A","paidDate":"2026-12-05","amount":250000.5}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").value("Số tiền phải là số nguyên (đồng)"));
        verifyNoInteractions(paymentService);
    }
}
