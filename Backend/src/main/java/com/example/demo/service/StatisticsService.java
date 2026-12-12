package com.example.demo.service;

import com.example.demo.dto.FeeStatisticsDTO;
import com.example.demo.dto.MonthlyStatisticsDTO;
import com.example.demo.dto.StatisticsOverviewDTO;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.util.*;

@Service
public class StatisticsService {

    @Autowired
    private FeeRepository feeRepository;

    @Autowired
    private BillRepository billRepository;

    @Autowired
    private PaymentRepository paymentRepository;

    public StatisticsOverviewDTO getOverview(String period, Long feeId) {
        String normalizedPeriod = validateAndNormalizePeriod(period);

        List<Fee> fees = (feeId != null)
                ? feeRepository.findById(feeId).map(List::of).orElse(List.of())
                : feeRepository.findAll();

        List<Bill> allFeeBills = billRepository.findAll().stream()
                .filter(b -> b.getFeeId() != null)
                .filter(b -> feeId == null || feeId.equals(b.getFeeId()))
                .toList();

        Map<Long, String> billPeriodMap = new HashMap<>();
        for (Bill b : allFeeBills) {
            billPeriodMap.put(b.getId(), b.getBillingPeriod());
        }

        List<Payment> payments = paymentRepository.search(feeId, null, null, null);
        List<Bill> unpaidBills = allFeeBills.stream()
                .filter(b -> b.getStatus() == BillStatus.UNPAID)
                .filter(b -> normalizedPeriod == null || normalizedPeriod.equals(b.getBillingPeriod()))
                .toList();

        Map<Long, Double> collectedByFee = new HashMap<>();
        Map<Long, Long> paidCountByFee = new HashMap<>();
        Map<String, Double> collectedByMonth = new HashMap<>();
        double totalCollected = 0.0;

        for (Payment p : payments) {
            String pPeriod = resolvePaymentPeriod(p, billPeriodMap);
            if (normalizedPeriod != null && !normalizedPeriod.equals(pPeriod)) {
                continue;
            }

            double amt = p.getAmount() != null ? p.getAmount() : 0.0;
            totalCollected += amt;
            collectedByFee.merge(p.getFeeId(), amt, Double::sum);
            paidCountByFee.merge(p.getFeeId(), 1L, Long::sum);

            if (isMonthOrOnce(pPeriod)) {
                collectedByMonth.merge(pPeriod, amt, Double::sum);
            }
        }

        Map<Long, Double> unpaidByFee = new HashMap<>();
        Map<Long, Long> unpaidCountByFee = new HashMap<>();
        Map<String, Double> unpaidByMonth = new HashMap<>();
        double totalUnpaid = 0.0;

        for (Bill b : unpaidBills) {
            double amt = b.getAmount() != null ? b.getAmount() : 0.0;
            totalUnpaid += amt;
            unpaidByFee.merge(b.getFeeId(), amt, Double::sum);
            unpaidCountByFee.merge(b.getFeeId(), 1L, Long::sum);

            if (isMonthOrOnce(b.getBillingPeriod())) {
                unpaidByMonth.merge(b.getBillingPeriod(), amt, Double::sum);
            }
        }

        List<FeeStatisticsDTO> byFee = new ArrayList<>();
        for (Fee f : fees) {
            byFee.add(new FeeStatisticsDTO(
                    f.getId(),
                    f.getName(),
                    f.getFeeType() != null ? f.getFeeType().name() : "",
                    collectedByFee.getOrDefault(f.getId(), 0.0),
                    unpaidByFee.getOrDefault(f.getId(), 0.0),
                    paidCountByFee.getOrDefault(f.getId(), 0L),
                    unpaidCountByFee.getOrDefault(f.getId(), 0L)
            ));
        }

        // Các tháng tăng dần, dòng "Thu một lần" (ONCE) ở cuối để tổng các dòng bằng tổng chung
        Set<String> allMonths = new TreeSet<>(Comparator.comparing((String m) -> ONCE.equals(m)).thenComparing(m -> m));
        allMonths.addAll(collectedByMonth.keySet());
        allMonths.addAll(unpaidByMonth.keySet());

        List<MonthlyStatisticsDTO> byMonth = new ArrayList<>();
        for (String m : allMonths) {
            byMonth.add(new MonthlyStatisticsDTO(
                    m,
                    collectedByMonth.getOrDefault(m, 0.0),
                    unpaidByMonth.getOrDefault(m, 0.0)
            ));
        }

        return new StatisticsOverviewDTO(totalCollected, totalUnpaid, byFee, byMonth);
    }

    public byte[] exportExcel(String period, Long feeId) throws IOException {
        StatisticsOverviewDTO data = getOverview(period, feeId);

        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            CellStyle moneyStyle = workbook.createCellStyle();
            DataFormat format = workbook.createDataFormat();
            moneyStyle.setDataFormat(format.getFormat("#,##0"));

            Sheet feeSheet = workbook.createSheet("Theo khoan thu");
            String[] feeHeaders = {"STT", "Khoản thu", "Loại", "Đã thu (VNĐ)", "Còn nợ (VNĐ)", "Lượt đã thu", "Hóa đơn chưa thu"};
            Row h1 = feeSheet.createRow(0);
            for (int i = 0; i < feeHeaders.length; i++) {
                Cell cell = h1.createCell(i);
                cell.setCellValue(feeHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            int rowIdx = 1;
            for (FeeStatisticsDTO item : data.getByFee()) {
                Row row = feeSheet.createRow(rowIdx);
                row.createCell(0).setCellValue(rowIdx);
                row.createCell(1).setCellValue(item.getFeeName());
                row.createCell(2).setCellValue("MANDATORY".equals(item.getFeeType()) ? "Bắt buộc" : "Tự nguyện");

                Cell cPaid = row.createCell(3);
                cPaid.setCellValue(item.getTotalCollected());
                cPaid.setCellStyle(moneyStyle);

                Cell cUnpaid = row.createCell(4);
                cUnpaid.setCellValue(item.getTotalUnpaid());
                cUnpaid.setCellStyle(moneyStyle);

                row.createCell(5).setCellValue(item.getPaidCount());
                row.createCell(6).setCellValue(item.getUnpaidCount());
                rowIdx++;
            }

            Row totalFeeRow = feeSheet.createRow(rowIdx);
            totalFeeRow.createCell(1).setCellValue("TỔNG CỘNG");
            totalFeeRow.getCell(1).setCellStyle(headerStyle);
            Cell totalFeePaid = totalFeeRow.createCell(3);
            totalFeePaid.setCellValue(data.getTotalCollected());
            totalFeePaid.setCellStyle(moneyStyle);
            Cell totalFeeUnpaid = totalFeeRow.createCell(4);
            totalFeeUnpaid.setCellValue(data.getTotalUnpaid());
            totalFeeUnpaid.setCellStyle(moneyStyle);

            for (int i = 0; i < feeHeaders.length; i++) {
                feeSheet.autoSizeColumn(i);
            }

            Sheet monthSheet = workbook.createSheet("Theo thang");
            String[] monthHeaders = {"Tháng", "Đã thu (VNĐ)", "Còn nợ (VNĐ)"};
            Row h2 = monthSheet.createRow(0);
            for (int i = 0; i < monthHeaders.length; i++) {
                Cell cell = h2.createCell(i);
                cell.setCellValue(monthHeaders[i]);
                cell.setCellStyle(headerStyle);
            }

            int mIdx = 1;
            for (MonthlyStatisticsDTO m : data.getByMonth()) {
                Row row = monthSheet.createRow(mIdx++);
                row.createCell(0).setCellValue(ONCE.equals(m.getMonth()) ? ONCE_LABEL : m.getMonth());

                Cell cPaid = row.createCell(1);
                cPaid.setCellValue(m.getTotalCollected());
                cPaid.setCellStyle(moneyStyle);

                Cell cUnpaid = row.createCell(2);
                cUnpaid.setCellValue(m.getTotalUnpaid());
                cUnpaid.setCellStyle(moneyStyle);
            }

            for (int i = 0; i < monthHeaders.length; i++) {
                monthSheet.autoSizeColumn(i);
            }

            workbook.write(out);
            return out.toByteArray();
        }
    }

    /** Kỳ thu của khoản thu một lần (bills.billing_period). */
    static final String ONCE = "ONCE";
    static final String ONCE_LABEL = "Thu một lần";

    private static boolean isMonthOrOnce(String period) {
        return period != null && (ONCE.equals(period) || period.matches("\\d{4}-\\d{2}"));
    }

    private String validateAndNormalizePeriod(String period) {
        if (period == null || period.isBlank()) {
            return null;
        }
        String trimmed = period.trim();
        if ("ONCE".equalsIgnoreCase(trimmed)) {
            return "ONCE";
        }
        if (!trimmed.matches("\\d{4}-\\d{2}")) {
            throw new BusinessException("Kỳ thu không hợp lệ. Định dạng đúng là yyyy-MM (ví dụ: 2026-12) hoặc ONCE.");
        }
        try {
            YearMonth.parse(trimmed);
            return trimmed;
        } catch (DateTimeParseException e) {
            throw new BusinessException("Tháng trong kỳ thu không hợp lệ (chỉ nhận từ 01 đến 12).");
        }
    }

    private String resolvePaymentPeriod(Payment p, Map<Long, String> billPeriodMap) {
        if (p.getBillId() != null) {
            return billPeriodMap.get(p.getBillId());
        }
        return p.getPaidDate() != null ? YearMonth.from(p.getPaidDate()).toString() : null;
    }
}