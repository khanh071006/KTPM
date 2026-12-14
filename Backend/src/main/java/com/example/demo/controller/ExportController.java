package com.example.demo.controller;

import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Resident;
import com.example.demo.entity.User;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.security.Roles;
import com.example.demo.service.ResidentService;
import com.example.demo.service.UserService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Comparator;
import java.util.List;

/**
 * Xuất Excel cho các nút "Xuất file" ở màn Căn hộ, Hóa đơn và Tài khoản.
 * Căn hộ, hóa đơn: Ban quản lý (/api/admin/**). Tài khoản: quản trị hệ thống và Ban quản lý (/api/admin/users/**).
 */
@RestController
public class ExportController {

    private static final MediaType XLSX =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final ApartmentRepository apartmentRepository;
    private final BillRepository billRepository;
    private final UserService userService;
    private final ResidentService residentService;

    public ExportController(ApartmentRepository apartmentRepository, BillRepository billRepository,
                            UserService userService, ResidentService residentService) {
        this.apartmentRepository = apartmentRepository;
        this.billRepository = billRepository;
        this.userService = userService;
        this.residentService = residentService;
    }

    private interface RowWriter<T> {
        Object[] row(T item);
    }

    private <T> ResponseEntity<byte[]> excel(String fileName, String sheetName, String[] headers,
                                             List<T> items, RowWriter<T> writer) throws IOException {
        try (Workbook wb = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = wb.createSheet(sheetName);
            CellStyle head = wb.createCellStyle();
            Font bold = wb.createFont();
            bold.setBold(true);
            head.setFont(bold);
            Row h = sheet.createRow(0);
            for (int i = 0; i < headers.length; i++) {
                Cell c = h.createCell(i);
                c.setCellValue(headers[i]);
                c.setCellStyle(head);
            }
            int r = 1;
            for (T item : items) {
                Row row = sheet.createRow(r++);
                Object[] values = writer.row(item);
                for (int i = 0; i < values.length; i++) {
                    Cell c = row.createCell(i);
                    Object v = values[i];
                    if (v instanceof Number n) {
                        c.setCellValue(n.doubleValue());
                    } else {
                        c.setCellValue(v == null ? "" : String.valueOf(v));
                    }
                }
            }
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }
            wb.write(out);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                    .contentType(XLSX)
                    .body(out.toByteArray());
        }
    }

    @GetMapping("/api/admin/export/apartments")
    public ResponseEntity<byte[]> apartments() throws IOException {
        List<Apartment> list = apartmentRepository.findAll().stream()
                .sorted(Comparator.comparing(Apartment::getApartmentNumber, Comparator.nullsLast(String::compareTo)))
                .toList();
        return excel("can-ho.xlsx", "Căn hộ",
                new String[]{"Mã căn", "Phòng", "Tầng", "Diện tích (m²)", "Loại", "Trạng thái", "Số cư dân"},
                list, a -> new Object[]{a.getApartmentNumber(), a.getRoomNumber(), a.getFloor(), a.getArea(),
                        a.getType(), a.getStatus(), a.getResidentIds() == null ? 0 : a.getResidentIds().size()});
    }

    @GetMapping("/api/admin/export/bills")
    public ResponseEntity<byte[]> bills() throws IOException {
        List<Bill> list = billRepository.findAll().stream()
                .sorted(Comparator.comparing(Bill::getId))
                .toList();
        return excel("hoa-don.xlsx", "Hóa đơn",
                new String[]{"Mã HĐ", "Căn hộ", "Loại", "Kỳ", "Nội dung", "Số tiền (đ)", "Hạn nộp", "Trạng thái"},
                list, b -> new Object[]{b.getId(), b.getApartmentNumber(), b.getBillType(), b.getBillingPeriod(),
                        b.getDescription(), b.getAmount(), b.getDueDate(),
                        b.isPaid() ? "Đã nộp" : (b.isTransferPending() ? "Chờ xác nhận chuyển khoản" : "Chưa nộp")});
    }

    @GetMapping("/api/admin/users/export")
    public ResponseEntity<byte[]> users() throws IOException {
        List<User> list = userService.allUsers();
        return excel("tai-khoan.xlsx", "Tài khoản",
                new String[]{"Mã TK", "Tên đăng nhập", "Vai trò", "Hoạt động", "Họ tên", "Căn hộ", "Email", "SĐT"},
                list, u -> {
                    Resident r = u.getResidentId() == null ? null : residentService.findById(u.getResidentId());
                    return new Object[]{u.getId(), u.getName(), Roles.label(u.getRole()), u.isActivation() ? "Có" : "Khóa",
                            r == null ? "" : r.getFullName(),
                            r == null || r.getApartmentNumbers() == null ? "" : String.join(", ", r.getApartmentNumbers()),
                            r == null ? "" : r.getEmail(), r == null ? "" : r.getPhone()};
                });
    }
}
