package com.example.demo.controller;

import com.example.demo.dto.utility.UtilityBillSaveResponse;
import com.example.demo.dto.utility.UtilityGridResponse;
import com.example.demo.enums.UtilityType;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.service.UtilityBillService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Issue #21: API /api/admin/utility-bills đúng mẫu đã chốt trong comment của issue. */
@ExtendWith(MockitoExtension.class)
class UtilityBillControllerTest {

    @Mock
    private UtilityBillService utilityBillService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UtilityBillController(utilityBillService))
                .setControllerAdvice(new ApiExceptionHandler())
                .build();
    }

    @Test
    void gridReturnsRowsWithNullForMissingCells() throws Exception {
        when(utilityBillService.grid("2026-12")).thenReturn(new UtilityGridResponse("2026-12", List.of(
                new UtilityGridResponse.Row("A0001", new UtilityGridResponse.Cell(31L, 350_000, "UNPAID"), null,
                        new UtilityGridResponse.Cell(33L, 220_000, "PAID")))));

        mockMvc.perform(get("/api/admin/utility-bills").param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rows[0].apartmentNumber").value("A0001"))
                .andExpect(jsonPath("$.rows[0].electricity.amount").value(350000))
                .andExpect(jsonPath("$.rows[0].water").doesNotExist())
                .andExpect(jsonPath("$.rows[0].internet.status").value("PAID"));
    }

    @Test
    void saveReturnsCountsAndRowErrors() throws Exception {
        when(utilityBillService.save(eq("2026-12"), anyList())).thenReturn(new UtilityBillSaveResponse("2026-12", 2, 1, 0,
                660_000, List.of(new UtilityBillSaveResponse.RowError(3, "A999", UtilityType.INTERNET,
                "Không tìm thấy căn hộ A999")), "Đã tạo 2 hóa đơn, cập nhật 1 hóa đơn, 1 dòng lỗi"));

        mockMvc.perform(post("/api/admin/utility-bills").contentType(MediaType.APPLICATION_JSON).content("""
                        {"period":"2026-12","items":[
                          {"apartmentNumber":"A101","type":"ELECTRICITY","amount":350000},
                          {"apartmentNumber":"A101","type":"WATER","amount":90000},
                          {"apartmentNumber":"A999","type":"INTERNET","amount":220000}]}"""))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(2))
                .andExpect(jsonPath("$.errors[0].row").value(3))
                .andExpect(jsonPath("$.errors[0].type").value("INTERNET"))
                .andExpect(jsonPath("$.message").value("Đã tạo 2 hóa đơn, cập nhật 1 hóa đơn, 1 dòng lỗi"));

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<com.example.demo.dto.utility.UtilityBillRequest.Item>> items = ArgumentCaptor.forClass(List.class);
        verify(utilityBillService).save(eq("2026-12"), items.capture());
        assertThat(items.getValue()).hasSize(3);
        assertThat(items.getValue().get(0).getAmount()).isEqualByComparingTo(new BigDecimal("350000"));
    }

    @Test
    void businessErrorsReturn400AndRaceReturns409() throws Exception {
        when(utilityBillService.save(any(), any()))
                .thenThrow(new BusinessException("Chưa có dòng nào để lưu"))
                .thenThrow(new DataIntegrityViolationException("uk_bills_fee_period_apartment"));

        mockMvc.perform(post("/api/admin/utility-bills").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Chưa có dòng nào để lưu"));
        mockMvc.perform(post("/api/admin/utility-bills").contentType(MediaType.APPLICATION_JSON).content("{\"items\":[]}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unknownTypeReturns400() throws Exception {
        mockMvc.perform(post("/api/admin/utility-bills").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"items\":[{\"apartmentNumber\":\"A101\",\"type\":\"GAS\",\"amount\":1}]}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(utilityBillService);
    }

    @Test
    void importPassesFileAndPeriod() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "thu-ho.xlsx",
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", new byte[]{1, 2, 3});
        when(utilityBillService.importExcel(any(MultipartFile.class), eq("2026-12"))).thenReturn(
                new UtilityBillSaveResponse("2026-12", 3, 0, 0, 660_000, List.of(), "Đã tạo 3 hóa đơn"));

        mockMvc.perform(multipart("/api/admin/utility-bills/import").file(file).param("period", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.created").value(3));
    }
}
