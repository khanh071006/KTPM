package com.example.demo.controller;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.service.ApartmentService;
import com.example.demo.service.BillService;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Cư dân chỉ xem được chi tiết (CCCD, SĐT, hóa đơn) của căn hộ mình ở; admin xem mọi căn. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UserApartmentDetailControllerTest {

    @Mock
    private ApartmentService apartmentService;
    @Mock
    private BillService billService;
    @Mock
    private ResidentService residentService;
    @Mock
    private UserService userService;

    @InjectMocks
    private UserApartmentDetailController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        when(apartmentService.getApartmentByNumber("A0002")).thenReturn(apartment("A0002", 11L));
        when(apartmentService.getApartmentByNumber("A0003")).thenReturn(apartment("A0003", 12L));
        when(userService.findByName("p1")).thenReturn(user("p1", 11L));
        Resident p1 = new Resident();
        p1.setId(11L);
        p1.setApartmentNumbers(Set.of("A0002"));
        when(residentService.findById(11L)).thenReturn(p1);
        when(billService.findByIdIn(any())).thenReturn(Set.of());
        when(residentService.findByIdIn(any())).thenReturn(Set.of());
    }

    @Test
    void residentCannotViewAnotherApartment() throws Exception {
        mockMvc.perform(get("/api/user/apartment-detail").param("apartmentNumber", "A0003")
                        .principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("Bạn chỉ được xem thông tin căn hộ của mình."));
        verifyNoInteractions(billService);
    }

    @Test
    void residentCanViewOwnApartment() throws Exception {
        mockMvc.perform(get("/api/user/apartment-detail").param("apartmentNumber", "A0002")
                        .principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.apartment.apartmentNumber").value("A0002"));
    }

    @Test
    void residentListedOnlyInProfileCanStillViewOwnApartment() throws Exception {
        when(apartmentService.getApartmentByNumber("A0002")).thenReturn(apartment("A0002"));

        mockMvc.perform(get("/api/user/apartment-detail").param("apartmentNumber", "A0002")
                        .principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isOk());
    }

    @Test
    void managerCanViewAnyApartment() throws Exception {
        mockMvc.perform(get("/api/user/apartment-detail").param("apartmentNumber", "A0003")
                        .principal(auth("quanly", "ROLE_MANAGER")))
                .andExpect(status().isOk());
        verify(userService, never()).findByName(any());
    }

    @Test
    void unknownApartmentStillReturns404() throws Exception {
        mockMvc.perform(get("/api/user/apartment-detail").param("apartmentNumber", "Z9999")
                        .principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isNotFound());
    }

    private static UsernamePasswordAuthenticationToken auth(String name, String role) {
        return new UsernamePasswordAuthenticationToken(name, null, List.of(new SimpleGrantedAuthority(role)));
    }

    private static Apartment apartment(String number, Long... residentIds) {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber(number);
        apartment.setResidentIds(Set.of(residentIds));
        apartment.setBillIds(Set.of());
        return apartment;
    }

    private static User user(String name, Long residentId) {
        User user = new User();
        user.setName(name);
        user.setResidentId(residentId);
        return user;
    }
}
