package com.example.demo.controller;

import com.example.demo.dto.household.HouseholdSummary;
import com.example.demo.entity.Apartment;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.ApartmentType;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.HouseholdService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.Collection;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Danh sách căn hộ hiển thị chủ hộ và số nhân khẩu (#11). */
@ExtendWith(MockitoExtension.class)
class ApartmentAPIControllerTest {

    @Mock private ApartmentService apartmentService;
    @Mock private HouseholdService householdService;
    @Mock private com.example.demo.repository.VehicleRepository vehicleRepository;
    @Mock private com.example.demo.repository.BillRepository billRepository;

    @InjectMocks
    private ApartmentAPIController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    private static Apartment apartment(long id, String number, ApartmentStatus status) {
        Apartment a = new Apartment();
        a.setId(id);
        a.setApartmentNumber(number);
        a.setRoomNumber("1");
        a.setFloor(1);
        a.setArea(60.0);
        a.setStatus(status);
        a.setType(ApartmentType.STANDARD);
        return a;
    }

    @Test
    @SuppressWarnings("unchecked")
    void listShowsHeadAndMemberCountWithOneHouseholdLookup() throws Exception {
        when(apartmentService.getAllApartments()).thenReturn(List.of(
                apartment(1, "A0001", ApartmentStatus.OCCUPIED), apartment(2, "A0002", ApartmentStatus.VACANT)));
        when(householdService.summaries(any())).thenReturn(Map.of("A0001",
                new HouseholdSummary(7L, "Nguyễn Văn An", 3, List.of("Nguyễn Văn An", "Trần Thị Bình", "Nguyễn Thị Cúc"))));

        mockMvc.perform(get("/api/apartments/list"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].apartmentNumber").value("A0001"))
                .andExpect(jsonPath("$[0].headId").value(7))
                .andExpect(jsonPath("$[0].headName").value("Nguyễn Văn An"))
                .andExpect(jsonPath("$[0].memberCount").value(3))
                .andExpect(jsonPath("$[0].residentName").value("Nguyễn Văn An, Trần Thị Bình, Nguyễn Thị Cúc"))
                // Căn trống: không có chủ hộ, 0 nhân khẩu
                .andExpect(jsonPath("$[1].headName").value(nullValue()))
                .andExpect(jsonPath("$[1].memberCount").value(0))
                .andExpect(jsonPath("$[1].residentName").value(""));

        ArgumentCaptor<Collection<String>> numbers = ArgumentCaptor.forClass(Collection.class);
        verify(householdService, times(1)).summaries(numbers.capture());
        assertThat(numbers.getValue()).containsExactly("A0001", "A0002");
    }

    @Test
    void filterAlsoShowsHeadAndMemberCount() throws Exception {
        when(apartmentService.filterApartments(anyMap())).thenReturn(List.of(apartment(3, "A0003", ApartmentStatus.RENT)));
        when(householdService.summaries(any())).thenReturn(Map.of("A0003",
                new HouseholdSummary(null, null, 2, List.of("Lê Văn Dũng", "Lê Thị Én"))));

        mockMvc.perform(get("/api/apartments/filter").param("status", "RENT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].headName").value(nullValue()))
                .andExpect(jsonPath("$[0].memberCount").value(2));
    }
}
