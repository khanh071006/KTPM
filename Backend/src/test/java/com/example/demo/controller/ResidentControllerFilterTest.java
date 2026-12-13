package com.example.demo.controller;

import com.example.demo.service.ApartmentService;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** API lọc cư dân nhận thêm tham số CCCD (#18). */
@ExtendWith(MockitoExtension.class)
class ResidentControllerFilterTest {

    @Mock private ResidentService residentService;
    @Mock private UserService userService;
    @Mock private ApartmentService apartmentService;

    @InjectMocks
    private ResidentController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        lenient().when(residentService.filterResidents(anyMap())).thenReturn(List.of());
        lenient().when(userService.allUsers()).thenReturn(List.of());
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> sentParams() {
        ArgumentCaptor<Map<String, Object>> params = ArgumentCaptor.forClass(Map.class);
        verify(residentService).filterResidents(params.capture());
        return params.getValue();
    }

    @Test
    void citizenIdIsPassedWithoutSpaces() throws Exception {
        mockMvc.perform(get("/api/residents/admin/filter").param("citizenId", " 0010 9000 "))
                .andExpect(status().isOk());

        assertThat(sentParams()).containsEntry("citizenId", "00109000");
    }

    @Test
    void blankCitizenIdIsIgnored() throws Exception {
        mockMvc.perform(get("/api/residents/filter").param("citizenId", "   ").param("fullName", "An"))
                .andExpect(status().isOk());

        Map<String, Object> params = sentParams();
        assertThat(params).doesNotContainKey("citizenId");
        assertThat(params).containsEntry("fullName", "An");
    }
}
