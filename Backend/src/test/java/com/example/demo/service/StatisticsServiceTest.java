package com.example.demo.service;

import com.example.demo.dto.StatisticsOverviewDTO;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.FeeType;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StatisticsServiceTest {

    @Mock
    private FeeRepository feeRepository;

    @Mock
    private BillRepository billRepository;

    @Mock
    private PaymentRepository paymentRepository;

    @InjectMocks
    private StatisticsService statisticsService;

    @Test
    void getOverview_filtersByBillingPeriodNotDueDate() {
        Fee fee = new Fee();
        fee.setId(1L);
        fee.setName("Phí dịch vụ");
        fee.setFeeType(FeeType.MANDATORY);

        Bill billNov = new Bill();
        billNov.setId(10L);
        billNov.setFeeId(1L);
        billNov.setBillingPeriod("2026-11");
        billNov.setDueDate(LocalDate.of(2026, 12, 5));
        billNov.setAmount(100000.0);
        billNov.setStatus(BillStatus.UNPAID);

        Bill billDec = new Bill();
        billDec.setId(11L);
        billDec.setFeeId(1L);
        billDec.setBillingPeriod("2026-12");
        billDec.setDueDate(LocalDate.of(2026, 12, 20));
        billDec.setAmount(200000.0);
        billDec.setStatus(BillStatus.PAID);

        Payment paymentDec = new Payment();
        paymentDec.setId(100L);
        paymentDec.setFeeId(1L);
        paymentDec.setBillId(11L);
        paymentDec.setAmount(200000.0);
        paymentDec.setPaidDate(LocalDate.of(2027, 1, 2));

        when(feeRepository.findAll()).thenReturn(List.of(fee));
        when(billRepository.findAll()).thenReturn(List.of(billNov, billDec));
        when(paymentRepository.search(any(), any(), any(), any())).thenReturn(List.of(paymentDec));

        StatisticsOverviewDTO result = statisticsService.getOverview("2026-12", null);

        assertEquals(200000.0, result.getTotalCollected());
        assertEquals(0.0, result.getTotalUnpaid());
    }

    @Test
    void getOverview_throwsOnInvalidPeriod() {
        assertThrows(IllegalArgumentException.class, () -> statisticsService.getOverview("2026-13", null));
        assertThrows(IllegalArgumentException.class, () -> statisticsService.getOverview("abc", null));
    }
}