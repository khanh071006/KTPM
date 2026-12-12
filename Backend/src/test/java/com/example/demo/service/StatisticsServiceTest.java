package com.example.demo.service;

import com.example.demo.dto.MonthlyStatisticsDTO;
import com.example.demo.dto.StatisticsOverviewDTO;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.FeeType;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.io.ByteArrayInputStream;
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
        assertThrows(BusinessException.class, () -> statisticsService.getOverview("2026-13", null));
        assertThrows(BusinessException.class, () -> statisticsService.getOverview("abc", null));
    }

    /** A6: khoản thu một lần có dòng "ONCE" ở cuối, nên tổng các dòng theo tháng bằng tổng chung. */
    @Test
    void getOverview_byMonthIncludesOneTimeRowSoTotalsMatch() {
        Fee monthly = new Fee();
        monthly.setId(1L);
        monthly.setName("Phí dịch vụ");
        monthly.setFeeType(FeeType.MANDATORY);
        Fee once = new Fee();
        once.setId(2L);
        once.setName("Phí sửa thang máy");
        once.setFeeType(FeeType.MANDATORY);

        Bill decPaid = bill(10L, 1L, "2026-12", 300_000.0, BillStatus.PAID);
        Bill onceUnpaid = bill(11L, 2L, "ONCE", 500_000.0, BillStatus.UNPAID);
        Bill oncePaid = bill(12L, 2L, "ONCE", 500_000.0, BillStatus.PAID);
        Payment payDec = payment(100L, 1L, 10L, 300_000.0);
        Payment payOnce = payment(101L, 2L, 12L, 500_000.0);

        when(feeRepository.findAll()).thenReturn(List.of(monthly, once));
        when(billRepository.findAll()).thenReturn(List.of(decPaid, onceUnpaid, oncePaid));
        when(paymentRepository.search(any(), any(), any(), any())).thenReturn(List.of(payOnce, payDec));

        StatisticsOverviewDTO result = statisticsService.getOverview(null, null);

        assertEquals(List.of("2026-12", "ONCE"), result.getByMonth().stream().map(MonthlyStatisticsDTO::getMonth).toList());
        MonthlyStatisticsDTO onceRow = result.getByMonth().get(1);
        assertEquals(500_000.0, onceRow.getTotalCollected());
        assertEquals(500_000.0, onceRow.getTotalUnpaid());
        assertEquals(result.getTotalCollected(),
                result.getByMonth().stream().mapToDouble(MonthlyStatisticsDTO::getTotalCollected).sum());
        assertEquals(result.getTotalUnpaid(),
                result.getByMonth().stream().mapToDouble(MonthlyStatisticsDTO::getTotalUnpaid).sum());
    }

    /** A6: sheet 2 của Excel ghi "Thu một lần" thay cho ONCE. */
    @Test
    void exportExcel_monthSheetShowsOneTimeLabel() throws Exception {
        Fee once = new Fee();
        once.setId(2L);
        once.setName("Phí sửa thang máy");
        once.setFeeType(FeeType.MANDATORY);
        when(feeRepository.findAll()).thenReturn(List.of(once));
        when(billRepository.findAll()).thenReturn(List.of(bill(11L, 2L, "ONCE", 500_000.0, BillStatus.UNPAID)));
        when(paymentRepository.search(any(), any(), any(), any())).thenReturn(List.of());

        byte[] bytes = statisticsService.exportExcel(null, null);

        try (Workbook workbook = new XSSFWorkbook(new ByteArrayInputStream(bytes))) {
            Sheet monthSheet = workbook.getSheetAt(1);
            assertEquals("Thu một lần", monthSheet.getRow(1).getCell(0).getStringCellValue());
            assertEquals(500_000.0, monthSheet.getRow(1).getCell(2).getNumericCellValue());
        }
    }

    private static Bill bill(Long id, Long feeId, String period, double amount, BillStatus status) {
        Bill bill = new Bill();
        bill.setId(id);
        bill.setFeeId(feeId);
        bill.setBillingPeriod(period);
        bill.setAmount(amount);
        bill.setStatus(status);
        return bill;
    }

    private static Payment payment(Long id, Long feeId, Long billId, double amount) {
        Payment payment = new Payment();
        payment.setId(id);
        payment.setFeeId(feeId);
        payment.setBillId(billId);
        payment.setAmount(amount);
        payment.setPaidDate(LocalDate.of(2026, 12, 5));
        return payment;
    }
}