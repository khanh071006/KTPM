package com.example.demo.controller;

import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.PaymentHistoryService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class PaymentHistoryControllerTest {

    @Mock
    private PaymentHistoryService paymentHistoryService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new PaymentHistoryController(paymentHistoryService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void returnsHistory() throws Exception {
        when(paymentHistoryService.history("A0001")).thenReturn(new ApartmentPaymentHistoryResponse(
                "A0001", 1, 0, 250_000, 0, 0, List.of(), List.of()));

        mockMvc.perform(get("/api/admin/apartments/A0001/payment-history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apartmentNumber").value("A0001"))
                .andExpect(jsonPath("$.unpaidAmount").value(250000));
    }

    @Test
    void unknownApartmentReturns404() throws Exception {
        when(paymentHistoryService.history("Z9999"))
                .thenThrow(new ResourceNotFoundException("Không tìm thấy căn hộ Z9999"));

        mockMvc.perform(get("/api/admin/apartments/Z9999/payment-history"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy căn hộ Z9999"));
    }
}
