package com.example.demo.controller;

import com.example.demo.entity.Fee;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Kiểm tra lớp REST: mã HTTP và thông báo lỗi tiếng Việt trả về cho frontend. */
@ExtendWith(MockitoExtension.class)
class FeeControllerTest {

    @Mock
    private FeeService feeService;

    private MockMvc mockMvc;

    private static final String VALID_BODY = """
            {"name":"Phí vệ sinh","feeType":"MANDATORY","calculationMethod":"FIXED",
             "unitPrice":50000,"cycle":"MONTHLY","dueDayOfMonth":15}
            """;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FeeController(feeService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void createReturns201() throws Exception {
        Fee saved = new Fee();
        saved.setId(1L);
        saved.setName("Phí vệ sinh");
        when(feeService.create(any())).thenReturn(saved);

        mockMvc.perform(post("/api/admin/fees").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Phí vệ sinh"));
    }

    @Test
    void emptyNameAndNegativePriceReturnFieldErrors() throws Exception {
        String body = """
                {"name":"  ","feeType":"MANDATORY","calculationMethod":"FIXED",
                 "unitPrice":-5000,"cycle":"MONTHLY","dueDayOfMonth":40}
                """;

        mockMvc.perform(post("/api/admin/fees").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").value("Tên khoản thu không được để trống"))
                .andExpect(jsonPath("$.errors.unitPrice").value("Đơn giá phải lớn hơn 0"))
                .andExpect(jsonPath("$.errors.dueDayOfMonth").value("Ngày hạn nộp phải từ 1 đến 28"));
        verify(feeService, never()).create(any());
    }

    @Test
    void textInNumberFieldReturns400() throws Exception {
        String body = VALID_BODY.replace("50000", "\"năm mươi nghìn\"");

        mockMvc.perform(post("/api/admin/fees").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").exists());
    }

    @Test
    void businessErrorReturns400WithMessage() throws Exception {
        when(feeService.create(any())).thenThrow(new BusinessException("Tên khoản thu \"Phí vệ sinh\" đã tồn tại"));

        mockMvc.perform(post("/api/admin/fees").contentType(MediaType.APPLICATION_JSON).content(VALID_BODY))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Tên khoản thu \"Phí vệ sinh\" đã tồn tại"));
    }

    @Test
    void unknownIdReturns404() throws Exception {
        when(feeService.getById(99L)).thenThrow(new ResourceNotFoundException("Không tìm thấy khoản thu có mã 99"));

        mockMvc.perform(get("/api/admin/fees/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy khoản thu có mã 99"));
    }

    @Test
    void deleteReturns204() throws Exception {
        mockMvc.perform(delete("/api/admin/fees/5")).andExpect(status().isNoContent());
        verify(feeService).delete(5L);
    }
}
