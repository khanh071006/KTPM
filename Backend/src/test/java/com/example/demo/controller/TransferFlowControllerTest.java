package com.example.demo.controller;

import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.entity.Bill;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.repository.BillRepository;
import com.example.demo.service.BillService;
import com.example.demo.service.PaymentService;
import com.example.demo.service.ResidentAccessService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Luồng cư dân báo chuyển khoản → thu ngân xác nhận hoặc từ chối. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class TransferFlowControllerTest {

    @Mock
    private BillRepository billRepository;
    @Mock
    private ResidentAccessService access;
    @Mock
    private PaymentService paymentService;
    @Mock
    private BillService billService;

    private MockMvc mvc;
    private Bill bill;

    @BeforeEach
    void setUp() {
        UserBillController userBill = new UserBillController(billRepository, access);
        CashierController cashier = new CashierController(billRepository, paymentService, billService, access);
        mvc = MockMvcBuilders.standaloneSetup(userBill, cashier)
                .setControllerAdvice(new ApiExceptionHandler()).build();

        bill = new Bill();
        bill.setId(7L);
        bill.setApartmentNumber("A0002");
        bill.setAmount(150000.0);
        bill.setFeeId(3L);
        bill.setStatus(BillStatus.UNPAID);
        when(billRepository.findById(7L)).thenReturn(Optional.of(bill));
        when(access.belongsTo("p1", "A0002")).thenReturn(true);
        when(access.belongsTo("p2", "A0002")).thenReturn(false);
    }

    private static UsernamePasswordAuthenticationToken auth(String name, String role) {
        return new UsernamePasswordAuthenticationToken(name, null, List.of(new SimpleGrantedAuthority(role)));
    }

    @Test
    void otherHouseholdCannotSeeOrReportBill() throws Exception {
        mvc.perform(get("/api/user/bills/7/payment-info").principal(auth("p2", "ROLE_USER")))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/user/bills/7/report-transfer").principal(auth("p2", "ROLE_USER")))
                .andExpect(status().isNotFound());
        assertNull(bill.getTransferReportedAt());
    }

    @Test
    void residentReportsTransferAndCannotReportTwice() throws Exception {
        mvc.perform(get("/api/user/bills/7/payment-info").principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.amount").value(150000))
                .andExpect(jsonPath("$.content").value("BLUEMOON HD7 A0002"))
                .andExpect(jsonPath("$.transferPending").value(false));

        mvc.perform(post("/api/user/bills/7/report-transfer").principal(auth("p1", "ROLE_USER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"note\":\"FT123\"}"))
                .andExpect(status().isOk());
        assertNotNull(bill.getTransferReportedAt());
        assertEquals("p1", bill.getTransferReportedBy());
        assertEquals("FT123", bill.getTransferNote());
        assertEquals(BillStatus.UNPAID, bill.getStatus(), "Chưa được tính là đã nộp khi thu ngân chưa xác nhận");

        mvc.perform(post("/api/user/bills/7/report-transfer").principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void cashierConfirmRecordsPaymentForFeeBill() throws Exception {
        bill.setTransferReportedAt(LocalDateTime.now());
        bill.setTransferReportedBy("p1");

        mvc.perform(post("/api/admin/cashier/transfers/7/confirm").principal(auth("thungan", "ROLE_CASHIER")))
                .andExpect(status().isOk());

        ArgumentCaptor<PaymentRequest> req = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService).record(req.capture(), eq("thungan"));
        assertEquals(7L, req.getValue().getBillId());
        assertEquals(150000.0, req.getValue().getAmount());
        verify(billService, never()).confirmPayment(anyLong(), anyString(), anyBoolean());
    }

    @Test
    void cashierCannotConfirmBillWithoutReportedTransfer() throws Exception {
        mvc.perform(post("/api/admin/cashier/transfers/7/confirm").principal(auth("thungan", "ROLE_CASHIER")))
                .andExpect(status().isBadRequest());
        verify(paymentService, never()).record(any(), anyString());
    }

    @Test
    void rejectNeedsReasonAndClearsPending() throws Exception {
        bill.setTransferReportedAt(LocalDateTime.now());

        mvc.perform(post("/api/admin/cashier/transfers/7/reject").principal(auth("thungan", "ROLE_CASHIER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\" \"}"))
                .andExpect(status().isBadRequest());
        assertTrue(bill.isTransferPending());

        mvc.perform(post("/api/admin/cashier/transfers/7/reject").principal(auth("thungan", "ROLE_CASHIER"))
                        .contentType(MediaType.APPLICATION_JSON).content("{\"reason\":\"Chưa thấy tiền về\"}"))
                .andExpect(status().isOk());
        assertFalse(bill.isTransferPending());
        assertEquals("Chưa thấy tiền về", bill.getTransferRejectReason());
    }
}
