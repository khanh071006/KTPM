package com.example.demo.service;

import com.example.demo.dto.utility.UtilityBillRequest;
import com.example.demo.dto.utility.UtilityBillSaveResponse;
import com.example.demo.dto.utility.UtilityBillSaveResponse.RowError;
import com.example.demo.dto.utility.UtilityGridResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.UtilityType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import lombok.RequiredArgsConstructor;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellType;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * Issue #21: thu hộ tiền điện, nước, internet. Mỗi loại là một khoản thu hệ thống; Ban quản trị nhập số tiền
 * của từng căn theo hóa đơn nhà cung cấp, hệ thống tạo (hoặc cập nhật) hóa đơn có fee_id, nên thu ở màn Thu phí
 * và vào thống kê, lịch sử nộp tiền, danh sách hộ chưa nộp như các khoản bắt buộc khác.
 */
@Service
@RequiredArgsConstructor
public class UtilityBillService {

    /** Trần số tiền một hóa đơn thu hộ, chặn nhập nhầm thừa chữ số. */
    public static final long MAX_AMOUNT = 100_000_000L;

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter PERIOD_LABEL = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final Map<String, UtilityType> EXCEL_HEADERS = Map.of(
            "tiền điện", UtilityType.ELECTRICITY,
            "tiền nước", UtilityType.WATER,
            "internet", UtilityType.INTERNET);

    private final FeeRepository feeRepository;
    private final BillRepository billRepository;
    private final ApartmentRepository apartmentRepository;
    private final BillGenerationService billGenerationService;
    private final BillService billService;

    /** Đồng hồ để lấy tháng hiện tại khi xem bảng; test thay bằng Clock.fixed. */
    Clock clock = Clock.systemDefaultZone();

    /** Một dòng cần lưu. row: thứ tự trong items (nhập tay) hoặc số dòng trong file Excel. */
    record Line(int row, String apartmentNumber, UtilityType type, BigDecimal amount, String parseError) {
    }

    // ===================== Khoản thu hệ thống =====================

    /** Khi khởi động: tạo ba khoản thu hệ thống "Tiền điện (thu hộ)", "Tiền nước (thu hộ)", "Internet (thu hộ)". */
    @Transactional
    public void ensureUtilityFees() {
        for (UtilityType type : UtilityType.values()) {
            if (feeRepository.findBySystemFee(type.getSystemFee()).isPresent()) {
                continue;
            }
            String name = feeRepository.findByNameIgnoreCase(type.getFeeName()).isPresent()
                    ? type.getFeeName() + " - hệ thống" : type.getFeeName();
            Fee fee = new Fee();
            fee.setName(name);
            fee.setSystemFee(type.getSystemFee());
            fee.setFeeType(FeeType.MANDATORY);
            fee.setCalculationMethod(CalculationMethod.FIXED);
            fee.setUnitPrice(null);
            fee.setCycle(FeeCycle.MONTHLY);
            fee.setDueDayOfMonth(FeeRules.DEFAULT_DUE_DAY);
            fee.setDescription(type.getLabel() + " thu hộ, số tiền từng căn theo hóa đơn nhà cung cấp. "
                    + "Nhập ở màn Thu hộ điện, nước, internet.");
            fee.setActive(true);
            feeRepository.save(fee);
        }
    }

    // ===================== Bảng nhập =====================

    /** Bảng của một kỳ: các căn đang có người ở, cộng các căn đã có hóa đơn thu hộ kỳ đó (dù nay đã trống). */
    @Transactional(readOnly = true)
    public UtilityGridResponse grid(String period) {
        String billingPeriod = month(period);
        Map<UtilityType, Fee> fees = fees();
        Map<String, Map<UtilityType, Bill>> bills = billsByApartment(fees, billingPeriod, false);

        Set<String> apartments = new TreeSet<>(bills.keySet());
        apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT)
                .forEach(a -> apartments.add(a.getApartmentNumber()));

        List<UtilityGridResponse.Row> rows = apartments.stream().map(number -> {
            Map<UtilityType, Bill> cells = bills.getOrDefault(number, Map.of());
            return new UtilityGridResponse.Row(number, cell(cells.get(UtilityType.ELECTRICITY)),
                    cell(cells.get(UtilityType.WATER)), cell(cells.get(UtilityType.INTERNET)));
        }).toList();
        return new UtilityGridResponse(billingPeriod, rows);
    }

    // ===================== Lưu số tiền =====================

    /** Nhập tay: mỗi phần tử của items là một dòng, row đếm từ 1. */
    @Transactional
    public UtilityBillSaveResponse save(String period, List<UtilityBillRequest.Item> items) {
        List<Line> lines = new ArrayList<>();
        if (items != null) {
            for (int i = 0; i < items.size(); i++) {
                UtilityBillRequest.Item item = items.get(i);
                lines.add(item == null ? new Line(i + 1, null, null, null, "Dòng trống")
                        : new Line(i + 1, item.getApartmentNumber(), item.getType(), item.getAmount(), null));
            }
        }
        return saveLines(period, lines);
    }

    /**
     * Lưu từng dòng: căn chưa có hóa đơn loại đó trong kỳ thì tạo mới, hóa đơn chưa nộp thì cập nhật số tiền,
     * hóa đơn đã nộp thì báo lỗi dòng đó. Dòng hợp lệ vẫn được lưu khi có dòng lỗi.
     */
    UtilityBillSaveResponse saveLines(String period, List<Line> lines) {
        if (lines.isEmpty()) {
            throw new BusinessException("Chưa có dòng nào để lưu");
        }
        Map<UtilityType, Fee> fees = fees();
        // Kỳ thu và hạn nộp theo cùng quy tắc với các khoản thu khác (3 tháng trước đến 1 tháng sau)
        String billingPeriod = billGenerationService.resolvePeriod(fees.get(UtilityType.ELECTRICITY), period);
        Map<String, Map<UtilityType, Bill>> existing = billsByApartment(fees, billingPeriod, true);
        Map<String, Apartment> apartments = new HashMap<>();
        Map<String, Integer> seen = new HashMap<>();

        int created = 0;
        int updated = 0;
        int unchanged = 0;
        long total = 0;
        List<RowError> errors = new ArrayList<>();
        for (Line line : lines) {
            String number = line.apartmentNumber() == null ? "" : line.apartmentNumber().trim().toUpperCase(Locale.ROOT);
            String problem = check(line, number, fees);
            Apartment apartment = null;
            if (problem == null) {
                apartment = apartments.computeIfAbsent(number, apartmentRepository::findByApartmentNumber);
                if (apartment == null) {
                    problem = "Không tìm thấy căn hộ " + number;
                }
            }
            if (problem == null) {
                number = apartment.getApartmentNumber();
                Integer firstRow = seen.putIfAbsent(number + "|" + line.type(), line.row());
                if (firstRow != null) {
                    problem = "Trùng với dòng " + firstRow + " (cùng căn hộ và loại thu hộ)";
                }
            }
            if (problem != null) {
                errors.add(new RowError(line.row(), number.isEmpty() ? null : number, line.type(), problem));
                continue;
            }

            long amount = line.amount().longValueExact();
            Bill bill = existing.getOrDefault(number, Map.of()).get(line.type());
            if (bill != null) {
                if (bill.isPaid()) {
                    errors.add(new RowError(line.row(), number, line.type(), "Hóa đơn " + lower(line.type()) + " kỳ "
                            + label(billingPeriod) + " của " + number + " đã nộp, không sửa được"));
                } else if (Math.round(bill.getAmount()) == amount) {
                    unchanged++;
                } else if (bill.isTransferPending()) {
                    errors.add(new RowError(line.row(), number, line.type(),
                            "Hóa đơn đang chờ xác nhận chuyển khoản, không thể sửa số tiền"));
                } else {
                    bill.setAmount((double) amount);
                    billRepository.save(bill);
                    updated++;
                    total += amount;
                }
                continue;
            }
            if (apartment.getStatus() == ApartmentStatus.VACANT) {
                errors.add(new RowError(line.row(), number, line.type(),
                        "Căn hộ " + number + " đang trống, không tạo hóa đơn thu hộ"));
                continue;
            }
            Fee fee = fees.get(line.type());
            billService.saveNewBill(newBill(fee, line.type(), billingPeriod, apartment, amount,
                    billGenerationService.dueDate(fee, billingPeriod)), apartment);
            created++;
            total += amount;
        }
        return new UtilityBillSaveResponse(billingPeriod, created, updated, unchanged, total, errors,
                summary(created, updated, unchanged, errors.size()));
    }

    /** Kiểm tra một dòng trước khi tra căn hộ; null nếu hợp lệ. */
    private static String check(Line line, String number, Map<UtilityType, Fee> fees) {
        if (line.parseError() != null) {
            return line.parseError();
        }
        if (number.isEmpty()) {
            return "Chưa nhập căn hộ";
        }
        if (line.type() == null) {
            return "Chưa chọn loại thu hộ (ELECTRICITY, WATER hoặc INTERNET)";
        }
        BigDecimal amount = line.amount();
        if (amount == null) {
            return "Chưa nhập số tiền";
        }
        if (amount.stripTrailingZeros().scale() > 0) {
            return "Số tiền phải là số nguyên đồng";
        }
        if (amount.signum() <= 0) {
            return "Số tiền phải lớn hơn 0";
        }
        if (amount.compareTo(BigDecimal.valueOf(MAX_AMOUNT)) > 0) {
            return "Số tiền tối đa " + FeeRules.money(MAX_AMOUNT) + " đ cho một hóa đơn";
        }
        Fee fee = fees.get(line.type());
        if (!fee.isActive()) {
            return "Khoản thu \"" + fee.getName() + "\" đã ngừng áp dụng";
        }
        return null;
    }

    // ===================== Nhập từ Excel =====================

    /**
     * Nhập từ file .xlsx: dòng đầu là tiêu đề có cột "Căn hộ" và ít nhất một trong các cột "Tiền điện", "Tiền nước",
     * "Internet" (không phân biệt hoa thường, thứ tự tùy ý). Ô trống thì bỏ qua. Lỗi trả về theo số dòng trong file.
     */
    @Transactional
    public UtilityBillSaveResponse importExcel(MultipartFile file, String period) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException("Vui lòng chọn file Excel (.xlsx)");
        }
        List<Line> lines;
        try (InputStream in = file.getInputStream(); Workbook workbook = new XSSFWorkbook(in)) {
            lines = readLines(workbook.getSheetAt(0));
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException("Không đọc được file. Hãy dùng file Excel .xlsx có dòng tiêu đề "
                    + "\"Căn hộ | Tiền điện | Tiền nước | Internet\"");
        }
        if (lines.isEmpty()) {
            throw new BusinessException("File không có số tiền nào để nhập");
        }
        return saveLines(period, lines);
    }

    static List<Line> readLines(Sheet sheet) {
        DataFormatter formatter = new DataFormatter();
        Row header = sheet.getRow(sheet.getFirstRowNum());
        Integer apartmentColumn = null;
        Map<Integer, UtilityType> typeColumns = new TreeMap<>();
        if (header != null) {
            for (Cell cell : header) {
                String title = formatter.formatCellValue(cell).trim().toLowerCase(Locale.forLanguageTag("vi"));
                if (title.equals("căn hộ")) {
                    apartmentColumn = cell.getColumnIndex();
                } else if (EXCEL_HEADERS.containsKey(title)) {
                    typeColumns.put(cell.getColumnIndex(), EXCEL_HEADERS.get(title));
                }
            }
        }
        if (apartmentColumn == null || typeColumns.isEmpty()) {
            throw new BusinessException("Dòng đầu của file phải là tiêu đề có cột \"Căn hộ\" và ít nhất một cột "
                    + "\"Tiền điện\", \"Tiền nước\" hoặc \"Internet\"");
        }

        List<Line> lines = new ArrayList<>();
        for (int r = sheet.getFirstRowNum() + 1; r <= sheet.getLastRowNum(); r++) {
            Row row = sheet.getRow(r);
            if (row == null) {
                continue;
            }
            String apartment = formatter.formatCellValue(row.getCell(apartmentColumn)).trim();
            for (Map.Entry<Integer, UtilityType> column : typeColumns.entrySet()) {
                Cell cell = row.getCell(column.getKey());
                String raw = formatter.formatCellValue(cell).trim();
                if (raw.isEmpty()) {
                    continue;
                }
                BigDecimal amount = amountOf(cell, raw);
                lines.add(new Line(r + 1, apartment, column.getValue(), amount,
                        amount == null ? "Số tiền không hợp lệ: \"" + raw + "\"" : null));
            }
        }
        return lines;
    }

    /** Ô số lấy giá trị số; ô chữ nhận "350000", "350.000", "350,000", "350 000". */
    private static BigDecimal amountOf(Cell cell, String raw) {
        CellType type = cell.getCellType() == CellType.FORMULA ? cell.getCachedFormulaResultType() : cell.getCellType();
        if (type == CellType.NUMERIC) {
            return BigDecimal.valueOf(cell.getNumericCellValue());
        }
        if (raw.matches("-?[0-9]+")) return new BigDecimal(raw);
        // Chỉ bỏ dấu phân nhóm khi các nhóm sau đều đủ ba chữ số và dùng cùng dấu.
        if (!raw.matches("-?[1-9][0-9]{0,2}([., ])[0-9]{3}(?:\\1[0-9]{3})*")) return null;
        return new BigDecimal(raw.replaceAll("[., ]", ""));
    }

    // ===================== Hỗ trợ =====================

    private Map<UtilityType, Fee> fees() {
        Map<UtilityType, Fee> fees = new EnumMap<>(UtilityType.class);
        for (UtilityType type : UtilityType.values()) {
            fees.put(type, feeRepository.findBySystemFee(type.getSystemFee()).orElseThrow(() ->
                    new ResourceNotFoundException("Chưa có khoản thu \"" + type.getFeeName()
                            + "\", hãy khởi động lại backend để tạo")));
        }
        return fees;
    }

    private Map<String, Map<UtilityType, Bill>> billsByApartment(Map<UtilityType, Fee> fees, String billingPeriod, boolean forUpdate) {
        Map<Long, UtilityType> typeByFeeId = new HashMap<>();
        fees.forEach((type, fee) -> typeByFeeId.put(fee.getId(), type));
        Map<String, Map<UtilityType, Bill>> result = new TreeMap<>();
        List<Bill> bills = forUpdate
                ? billRepository.findAllByFeeIdInAndBillingPeriodOrderByIdAsc(typeByFeeId.keySet(), billingPeriod)
                : billRepository.findByFeeIdInAndBillingPeriod(typeByFeeId.keySet(), billingPeriod);
        for (Bill bill : bills) {
            result.computeIfAbsent(bill.getApartmentNumber(), k -> new EnumMap<>(UtilityType.class))
                    .put(typeByFeeId.get(bill.getFeeId()), bill);
        }
        return result;
    }

    /** Kỳ để xem bảng: yyyy-MM (xem được cả kỳ cũ), bỏ trống thì lấy tháng hiện tại. */
    private String month(String period) {
        if (period == null || period.isBlank()) {
            return YearMonth.now(clock).format(PERIOD_FORMAT);
        }
        try {
            return YearMonth.parse(period.trim(), PERIOD_FORMAT).format(PERIOD_FORMAT);
        } catch (DateTimeParseException e) {
            throw new BusinessException("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12");
        }
    }

    private static UtilityGridResponse.Cell cell(Bill bill) {
        return bill == null ? null
                : new UtilityGridResponse.Cell(bill.getId(), Math.round(bill.getAmount()), bill.isTransferPending() ? "PENDING" : bill.getStatus().name());
    }

    private static Bill newBill(Fee fee, UtilityType type, String billingPeriod, Apartment apartment,
                                long amount, LocalDate dueDate) {
        Bill bill = new Bill();
        bill.setFeeId(fee.getId());
        bill.setBillingPeriod(billingPeriod);
        bill.setApartmentNumber(apartment.getApartmentNumber());
        bill.setBillType(type.getBillType());
        bill.setAmount((double) amount);
        bill.setDueDate(dueDate);
        bill.setStatus(BillStatus.UNPAID);
        bill.setDescription(type.getLabel() + " tháng " + label(billingPeriod) + " - căn hộ " + apartment.getApartmentNumber());
        return bill;
    }

    private static String label(String billingPeriod) {
        return YearMonth.parse(billingPeriod, PERIOD_FORMAT).format(PERIOD_LABEL);
    }

    private static String lower(UtilityType type) {
        return type.getLabel().toLowerCase(Locale.forLanguageTag("vi"));
    }

    private static String summary(int created, int updated, int unchanged, int errors) {
        List<String> parts = new ArrayList<>();
        if (created > 0) parts.add("Đã tạo " + created + " hóa đơn");
        if (updated > 0) parts.add((parts.isEmpty() ? "Đã cập nhật " : "cập nhật ") + updated + " hóa đơn");
        if (unchanged > 0) parts.add(unchanged + " dòng không đổi");
        if (errors > 0) parts.add(errors + " dòng lỗi");
        return parts.isEmpty() ? "Không có thay đổi" : String.join(", ", parts);
    }
}
