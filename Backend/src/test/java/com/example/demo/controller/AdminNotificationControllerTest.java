package com.example.demo.controller;

import com.example.demo.entity.Resident;
import com.example.demo.service.ManualNotificationService;
import com.example.demo.service.NotificationService;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.http.converter.StringHttpMessageConverter;
import org.springframework.http.converter.json.MappingJackson2HttpMessageConverter;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A6: nhắc nộp với mã cư dân không tồn tại hoặc nội dung trống thì báo 400 và không gửi cho ai. */
@ExtendWith(MockitoExtension.class)
class AdminNotificationControllerTest {

    @Mock
    private NotificationService notificationService;
    @Mock
    private ResidentService residentService;
    @Mock
    private ManualNotificationService manualNotificationService;
    @Mock
    private UserService userService;

    @InjectMocks
    private AdminNotificationController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        // Spring Boot trả chuỗi bằng UTF-8; MockMvc độc lập mặc định ISO-8859-1 nên khai báo lại
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setMessageConverters(new StringHttpMessageConverter(StandardCharsets.UTF_8),
                        new MappingJackson2HttpMessageConverter())
                .build();
    }

    @Test
    void unknownResidentIdReturns400AndSendsNothing() throws Exception {
        when(residentService.findAllById(List.of(1L, 999L))).thenReturn(List.of(resident(1L)));

        mockMvc.perform(post("/api/admin/send-noti").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentIds\":[1,999],\"message\":\"Nhắc nộp phí dịch vụ tháng 12\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Không tìm thấy cư dân có mã: 999"));

        verifyNoInteractions(notificationService, manualNotificationService);
    }

    @Test
    void blankMessageReturns400() throws Exception {
        mockMvc.perform(post("/api/admin/send-noti").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentIds\":[1],\"message\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().string("Vui lòng nhập nội dung thông báo"));

        verifyNoInteractions(notificationService, manualNotificationService);
    }

    @Test
    void validRequestSendsToEveryResident() throws Exception {
        when(residentService.findAllById(List.of(1L, 2L))).thenReturn(List.of(resident(1L), resident(2L)));

        mockMvc.perform(post("/api/admin/send-noti").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"residentIds\":[1,2],\"message\":\"Nhắc nộp phí\"}"))
                .andExpect(status().isOk());

        verify(notificationService).createNotification(1L, "Nhắc nộp phí", null, null);
        verify(notificationService).createNotification(2L, "Nhắc nộp phí", null, null);
        verify(manualNotificationService).createManualNotification(List.of(1L, 2L), "Nhắc nộp phí");
    }

    private static Resident resident(Long id) {
        Resident r = new Resident();
        r.setId(id);
        return r;
    }
}
