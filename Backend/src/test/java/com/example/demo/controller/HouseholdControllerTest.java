package com.example.demo.controller;

import com.example.demo.dto.household.ChangeHeadRequest;
import com.example.demo.dto.household.HouseholdResponse;
import com.example.demo.enums.ResidentStatus;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.service.HouseholdService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.beanvalidation.LocalValidatorFactoryBean;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API /api/admin/households/{apartmentNumber}: xem thành viên và đổi chủ hộ. */
@ExtendWith(MockitoExtension.class)
class HouseholdControllerTest {

    @Mock private HouseholdService householdService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        LocalValidatorFactoryBean validator = new LocalValidatorFactoryBean();
        validator.afterPropertiesSet();
        mockMvc = MockMvcBuilders.standaloneSetup(new HouseholdController(householdService))
                .setControllerAdvice(new ApiExceptionHandler())
                .setValidator(validator)
                .build();
    }

    private static HouseholdResponse household(String message) {
        return new HouseholdResponse("A0001", 2L, "Trần Thị Bình", List.of(
                new HouseholdResponse.Member(2L, "Trần Thị Bình", "Chủ hộ", true, null, ResidentStatus.THUONGTRU),
                new HouseholdResponse.Member(1L, "Nguyễn Văn An", "Chồng", false, null, ResidentStatus.THUONGTRU)),
                message);
    }

    @Test
    void changeHeadReturnsHousehold() throws Exception {
        when(householdService.changeHead(eq("A0001"), any(ChangeHeadRequest.class))).thenReturn(household("Đã chuyển"));

        mockMvc.perform(put("/api/admin/households/A0001/head").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newHeadId\":2,\"oldHeadRelationship\":\"Chồng\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.headId").value(2))
                .andExpect(jsonPath("$.members[1].relationshipToHead").value("Chồng"))
                .andExpect(jsonPath("$.message").value("Đã chuyển"));

        ArgumentCaptor<ChangeHeadRequest> sent = ArgumentCaptor.forClass(ChangeHeadRequest.class);
        verify(householdService).changeHead(eq("A0001"), sent.capture());
        assertThat(sent.getValue().getNewHeadId()).isEqualTo(2L);
        assertThat(sent.getValue().getOldHeadRelationship()).isEqualTo("Chồng");
    }

    @Test
    void missingNewHeadOrTooLongRelationshipIs400() throws Exception {
        mockMvc.perform(put("/api/admin/households/A0001/head").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"oldHeadRelationship\":\"" + "x".repeat(51) + "\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.newHeadId").value("Vui lòng chọn thành viên làm chủ hộ mới"))
                .andExpect(jsonPath("$.errors.oldHeadRelationship").value("Quan hệ với chủ hộ tối đa 50 ký tự"));
        verifyNoInteractions(householdService);
    }

    @Test
    void businessErrorIs400AndUnknownApartmentIs404() throws Exception {
        when(householdService.changeHead(eq("A0001"), any())).thenThrow(new BusinessException("Nguyễn Văn An đã là chủ hộ của căn hộ A0001"));
        when(householdService.members("A999")).thenThrow(new ResourceNotFoundException("Không tìm thấy căn hộ A999"));

        mockMvc.perform(put("/api/admin/households/A0001/head").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"newHeadId\":1,\"oldHeadRelationship\":\"Chồng\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Nguyễn Văn An đã là chủ hộ của căn hộ A0001"));
        mockMvc.perform(get("/api/admin/households/A999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Không tìm thấy căn hộ A999"));
    }
}
