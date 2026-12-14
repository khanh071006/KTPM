package com.example.demo.controller;

import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.entity.Bill;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.ApiExceptionHandler;
import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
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
    @Mock
    private PaymentRepository paymentRepository;
    @Mock
    private FeeRepository feeRepository;

    private MockMvc mvc;
    private Bill bill;

    private UserBillController userBill;

    @BeforeEach
    void setUp() {
        userBill = new UserBillController(billRepository, access);
        CashierController cashier = new CashierController(billRepository, paymentService, billService, access,
                paymentRepository, feeRepository);
        mvc = MockMvcBuilders.standaloneSetup(userBill, cashier)
                .setControllerAdvice(new ApiExceptionHandler()).build();

        bill = new Bill();
        bill.setId(7L);
        bill.setApartmentNumber("A0002");
        bill.setAmount(150000.0);
        bill.setFeeId(3L);
        bill.setStatus(BillStatus.UNPAID);
        when(billRepository.findByIdForUpdate(7L)).thenReturn(Optional.of(bill));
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
    void unconfiguredBankRejectsReport() throws Exception {
        mvc.perform(post("/api/user/bills/7/report-transfer").principal(auth("p1", "ROLE_USER")))
                .andExpect(status().isBadRequest());
        verify(billRepository, never()).save(any());
    }

    @Test
    void residentReportsTransferAndCannotReportTwice() throws Exception {
        org.springframework.test.util.ReflectionTestUtils.setField(userBill, "bankId", "TEST");
        org.springframework.test.util.ReflectionTestUtils.setField(userBill, "accountNo", "12345");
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
        assertEquals("TRANSFER", req.getValue().getMethod());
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

    @Test
    void quickCollectRecordsCashReceiptPerBill() throws Exception {
        Bill second = new Bill();
        second.setId(8L);
        second.setApartmentNumber("A0002");
        second.setAmount(50000.0);
        when(billRepository.findByIdForUpdate(8L)).thenReturn(Optional.of(second));
        when(paymentService.record(any(), eq("thungan"))).thenAnswer(inv -> {
            PaymentRequest r = inv.getArgument(0);
            return new PaymentResponse(r.getBillId(), 3L, "Phí dịch vụ", r.getBillId(), null, "A0002",
                    r.getPayerName(), r.getAmount(), r.getPaidDate(), "thungan", null, LocalDateTime.now());
        });

        mvc.perform(post("/api/admin/cashier/collect").principal(auth("thungan", "ROLE_CASHIER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentNumber\":\"a0002\",\"billIds\":[7,8],\"payerName\":\"Nguyễn Văn A\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(200000.0))
                .andExpect(jsonPath("$.receipts.length()").value(2));

        ArgumentCaptor<PaymentRequest> req = ArgumentCaptor.forClass(PaymentRequest.class);
        verify(paymentService, times(2)).record(req.capture(), eq("thungan"));
        assertTrue(req.getAllValues().stream().allMatch(r -> "CASH".equals(r.getMethod())));
    }

    @Test
    void quickCollectRejectsBillOfAnotherApartment() throws Exception {
        mvc.perform(post("/api/admin/cashier/collect").principal(auth("thungan", "ROLE_CASHIER"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"apartmentNumber\":\"A0003\",\"billIds\":[7],\"payerName\":\"B\"}"))
                .andExpect(status().isBadRequest());
        verify(paymentService, never()).record(any(), anyString());
    }

    @Test
    void dailyReportSplitsCashAndTransfer() throws Exception {
        Payment cash = payment(1L, 100000, "CASH", "thungan");
        Payment transfer = payment(2L, 50000, "TRANSFER", "thungan");
        Payment legacy = payment(3L, 20000, null, "quanly");
        when(paymentRepository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThanOrderByCreatedAtAsc(any(), any()))
                .thenReturn(List.of(cash, transfer, legacy));
        Fee fee = new Fee();
        fee.setId(3L);
        fee.setName("Phí dịch vụ");
        when(feeRepository.findAllById(any())).thenReturn(List.of(fee));

        mvc.perform(get("/api/admin/cashier/daily-report").param("date", "2026-12-14")
                        .principal(auth("thungan", "ROLE_CASHIER")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.count").value(3))
                .andExpect(jsonPath("$.total").value(170000.0))
                .andExpect(jsonPath("$.cash").value(100000.0))
                .andExpect(jsonPath("$.unknown").value(20000.0))
                .andExpect(jsonPath("$.items[2].method").value("UNKNOWN"))
                .andExpect(jsonPath("$.transfer").value(50000.0))
                .andExpect(jsonPath("$.byCollector.length()").value(2))
                .andExpect(jsonPath("$.byFee[0].feeName").value("Phí dịch vụ"));
    }

    private static Payment payment(Long id, double amount, String method, String collector) {
        Payment p = new Payment();
        p.setId(id);
        p.setFeeId(3L);
        p.setAmount(amount);
        p.setMethod(method);
        p.setCollectedBy(collector);
        p.setApartmentNumber("A0002");
        p.setPayerName("A");
        return p;
    }
}
