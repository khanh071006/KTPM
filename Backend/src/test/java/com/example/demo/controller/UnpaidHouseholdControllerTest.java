package com.example.demo.controller;

import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Resident;
import com.example.demo.enums.BillStatus;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** A5: căn không có chủ hộ thì hiện "Chưa có chủ hộ", không lấy tên thành viên đầu tiên. */
@ExtendWith(MockitoExtension.class)
class UnpaidHouseholdControllerTest {

    @Mock
    private BillRepository billRepository;
    @Mock
    private FeeRepository feeRepository;
    @Mock
    private ResidentRepository residentRepository;

    @InjectMocks
    private UnpaidHouseholdController controller;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
        Fee fee = new Fee();
        fee.setId(1L);
        fee.setName("Phí dịch vụ");
        when(feeRepository.findAll()).thenReturn(List.of(fee));
    }

    @Test
    void apartmentWithoutHeadShowsNoHeadLabel() throws Exception {
        when(billRepository.findFeeBills(any(), any(), isNull())).thenReturn(List.of(bill(10L, "A101")));
        when(residentRepository.findByApartmentNumber("A101"))
                .thenReturn(List.of(resident(2L, "Nguyễn Văn Bình", false)));

        mockMvc.perform(get("/api/admin/unpaid-households"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].headName").value("Chưa có chủ hộ"))
                .andExpect(jsonPath("$[0].residentIds[0]").value(2));
    }

    @Test
    void emptyApartmentShowsNoHeadLabel() throws Exception {
        when(billRepository.findFeeBills(any(), any(), isNull())).thenReturn(List.of(bill(11L, "A102")));
        when(residentRepository.findByApartmentNumber("A102")).thenReturn(List.of());

        mockMvc.perform(get("/api/admin/unpaid-households"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].headName").value("Chưa có chủ hộ"));
    }

    @Test
    void headNameIsShownWhenHouseholdHasHead() throws Exception {
        when(billRepository.findFeeBills(any(), any(), isNull())).thenReturn(List.of(bill(12L, "A103")));
        when(residentRepository.findByApartmentNumber("A103")).thenReturn(List.of(
                resident(3L, "Trần Văn Con", false), resident(4L, "Trần Văn Chủ", true)));

        mockMvc.perform(get("/api/admin/unpaid-households"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].headName").value("Trần Văn Chủ"));
    }

    private static Bill bill(Long id, String apartment) {
        Bill bill = new Bill();
        bill.setId(id);
        bill.setFeeId(1L);
        bill.setBillingPeriod("2026-12");
        bill.setApartmentNumber(apartment);
        bill.setAmount(280_000.0);
        bill.setStatus(BillStatus.UNPAID);
        return bill;
    }

    private static Resident resident(Long id, String name, boolean head) {
        Resident r = new Resident();
        r.setId(id);
        r.setFullName(name);
        r.setHouseholdHead(head);
        r.setRelationshipToHead(head ? "Chủ hộ" : "Con");
        return r;
    }
}
