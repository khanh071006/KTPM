package com.example.demo.service;

import com.example.demo.dto.utility.UtilityBillRequest.Item;
import com.example.demo.dto.utility.UtilityBillSaveResponse;
import com.example.demo.dto.utility.UtilityGridResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.SystemFee;
import com.example.demo.enums.UtilityType;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/** Issue #21: nhập số tiền thu hộ điện, nước, internet theo căn và tháng. */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class UtilityBillServiceTest {

    @Mock private FeeRepository feeRepository;
    @Mock private BillRepository billRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private BillGenerationService billGenerationService;
    @Mock private BillService billService;

    @InjectMocks
    private UtilityBillService service;

    private final List<Bill> existingBills = new ArrayList<>();

    @BeforeEach
    void setUp() {
        service.clock = Clock.fixed(LocalDate.of(2026, 12, 12).atStartOfDay(ZoneId.systemDefault()).toInstant(),
                ZoneId.systemDefault());
        long id = 20;
        for (UtilityType type : UtilityType.values()) {
            Fee fee = new Fee();
            fee.setId(id++);
            fee.setName(type.getFeeName());
            fee.setSystemFee(type.getSystemFee());
            fee.setDueDayOfMonth(10);
            fee.setActive(true);
            when(feeRepository.findBySystemFee(type.getSystemFee())).thenReturn(Optional.of(fee));
        }
        when(billGenerationService.resolvePeriod(any(), eq("2026-12"))).thenReturn("2026-12");
        when(billGenerationService.dueDate(any(), eq("2026-12"))).thenReturn(LocalDate.of(2026, 12, 22));
        when(billRepository.findAllByFeeIdInAndBillingPeriodOrderByIdAsc(any(), eq("2026-12"))).thenReturn(existingBills);
        when(billRepository.findByFeeIdInAndBillingPeriod(any(), eq("2026-12"))).thenReturn(existingBills);
        when(apartmentRepository.findByApartmentNumber(anyString())).thenReturn(null);
        apartment("A0001", ApartmentStatus.OCCUPIED);
        apartment("A0002", ApartmentStatus.RENT);
        apartment("A0003", ApartmentStatus.VACANT);
    }

    @Test
    void createsBillsWithFeeIdTypeAndDescription() {
        UtilityBillSaveResponse result = service.save("2026-12", List.of(
                item("a0001", UtilityType.ELECTRICITY, 350_000),
                item("A0001", UtilityType.INTERNET, 220_000)));

        ArgumentCaptor<Bill> bills = ArgumentCaptor.forClass(Bill.class);
        verify(billService, times(2)).saveNewBill(bills.capture(), any());
        Bill electricity = bills.getAllValues().get(0);
        assertThat(electricity.getFeeId()).isEqualTo(20L);
        assertThat(electricity.getBillType()).isEqualTo(BillType.ELECTRICITY);
        assertThat(electricity.getApartmentNumber()).isEqualTo("A0001");
        assertThat(electricity.getAmount()).isEqualTo(350_000.0);
        assertThat(electricity.getBillingPeriod()).isEqualTo("2026-12");
        assertThat(electricity.getDueDate()).isEqualTo(LocalDate.of(2026, 12, 22));
        assertThat(electricity.getStatus()).isEqualTo(BillStatus.UNPAID);
        assertThat(electricity.getDescription()).isEqualTo("Tiền điện tháng 12/2026 - căn hộ A0001");
        assertThat(bills.getAllValues().get(1).getBillType()).isEqualTo(BillType.INTERNET);
        assertThat(bills.getAllValues().get(1).getFeeId()).isEqualTo(22L);

        assertThat(result.created()).isEqualTo(2);
        assertThat(result.totalAmount()).isEqualTo(570_000L);
        assertThat(result.errors()).isEmpty();
        assertThat(result.message()).isEqualTo("Đã tạo 2 hóa đơn");
    }

    @Test
    void pendingTransferProtectsReportedAmount() {
        Bill water = bill(32L, 21L, "A0002", 90_000, BillStatus.UNPAID);
        water.setTransferReportedAt(java.time.LocalDateTime.now());
        existingBills.add(water);
        UtilityBillSaveResponse result = service.save("2026-12", List.of(
                item("A0002", UtilityType.WATER, 95_000)));
        assertThat(result.errors()).hasSize(1);
        assertThat(result.updated()).isZero();
        assertThat(water.getAmount()).isEqualTo(90_000.0);
        verify(billRepository, never()).save(any());
    }

    @Test
    void updatesUnpaidKeepsSameAndRejectsPaid() {
        Bill unpaid = bill(31L, 20L, "A0001", 300_000, BillStatus.UNPAID);
        Bill same = bill(32L, 21L, "A0001", 90_000, BillStatus.UNPAID);
        Bill paid = bill(33L, 22L, "A0001", 220_000, BillStatus.PAID);
        existingBills.addAll(List.of(unpaid, same, paid));

        UtilityBillSaveResponse result = service.save("2026-12", List.of(
                item("A0001", UtilityType.ELECTRICITY, 350_000),
                item("A0001", UtilityType.WATER, 90_000),
                item("A0001", UtilityType.INTERNET, 250_000)));

        assertThat(unpaid.getAmount()).isEqualTo(350_000.0);
        verify(billRepository).save(unpaid);
        verify(billRepository, never()).save(same);
        assertThat(paid.getAmount()).isEqualTo(220_000.0);
        verifyNoInteractions(billService);
        assertThat(result.updated()).isEqualTo(1);
        assertThat(result.unchanged()).isEqualTo(1);
        assertThat(result.totalAmount()).isEqualTo(350_000L);
        assertThat(result.errors()).singleElement().satisfies(e -> {
            assertThat(e.row()).isEqualTo(3);
            assertThat(e.message()).isEqualTo("Hóa đơn internet kỳ 12/2026 của A0001 đã nộp, không sửa được");
        });
        assertThat(result.message()).isEqualTo("Đã cập nhật 1 hóa đơn, 1 dòng không đổi, 1 dòng lỗi");
    }

    @Test
    void invalidRowsAreReportedAndValidRowsStillSaved() {
        UtilityBillSaveResponse result = service.save("2026-12", List.of(
                item("A0001", UtilityType.ELECTRICITY, 350_000),
                item("A999", UtilityType.WATER, 90_000),
                item("A0003", UtilityType.WATER, 90_000),
                new Item("A0002", UtilityType.WATER, new BigDecimal("90000.5")),
                item("A0002", UtilityType.WATER, 0),
                item("A0002", UtilityType.WATER, 100_000_001),
                new Item("A0002", null, BigDecimal.TEN),
                new Item(" ", UtilityType.WATER, BigDecimal.TEN),
                new Item("A0002", UtilityType.WATER, null),
                item("a0001", UtilityType.ELECTRICITY, 360_000)));

        verify(billService, times(1)).saveNewBill(any(), any());
        assertThat(result.created()).isEqualTo(1);
        assertThat(result.errors()).extracting(UtilityBillSaveResponse.RowError::row)
                .containsExactly(2, 3, 4, 5, 6, 7, 8, 9, 10);
        assertThat(result.errors()).extracting(UtilityBillSaveResponse.RowError::message).containsExactly(
                "Không tìm thấy căn hộ A999",
                "Căn hộ A0003 đang trống, không tạo hóa đơn thu hộ",
                "Số tiền phải là số nguyên đồng",
                "Số tiền phải lớn hơn 0",
                "Số tiền tối đa 100.000.000 đ cho một hóa đơn",
                "Chưa chọn loại thu hộ (ELECTRICITY, WATER hoặc INTERNET)",
                "Chưa nhập căn hộ",
                "Chưa nhập số tiền",
                "Trùng với dòng 1 (cùng căn hộ và loại thu hộ)");
        assertThat(result.message()).isEqualTo("Đã tạo 1 hóa đơn, 9 dòng lỗi");
    }

    @Test
    void inactiveFeeRowIsRejected() {
        feeRepository.findBySystemFee(SystemFee.WATER).orElseThrow().setActive(false);

        UtilityBillSaveResponse result = service.save("2026-12", List.of(item("A0001", UtilityType.WATER, 90_000)));

        assertThat(result.errors()).singleElement()
                .satisfies(e -> assertThat(e.message()).isEqualTo("Khoản thu \"Tiền nước (thu hộ)\" đã ngừng áp dụng"));
    }

    @Test
    void emptyRequestAndBadPeriodAreRejected() {
        assertThatThrownBy(() -> service.save("2026-12", List.of()))
                .isInstanceOf(BusinessException.class).hasMessage("Chưa có dòng nào để lưu");
        assertThatThrownBy(() -> service.save("2026-12", null)).isInstanceOf(BusinessException.class);

        when(billGenerationService.resolvePeriod(any(), eq("2026-06")))
                .thenThrow(new BusinessException("Chỉ tạo được hóa đơn cho kỳ từ 09/2026 đến 01/2027"));
        assertThatThrownBy(() -> service.save("2026-06", List.of(item("A0001", UtilityType.WATER, 1))))
                .isInstanceOf(BusinessException.class);
        verifyNoInteractions(billService);
    }

    @Test
    void gridListsOccupiedApartmentsAndApartmentsWithBills() {
        existingBills.add(bill(31L, 20L, "A0001", 350_000, BillStatus.UNPAID));
        existingBills.add(bill(33L, 22L, "A0001", 220_000, BillStatus.PAID));
        existingBills.add(bill(34L, 21L, "A0003", 80_000, BillStatus.UNPAID)); // căn nay đã trống
        when(apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT))
                .thenReturn(List.of(apt("A0001", ApartmentStatus.OCCUPIED), apt("A0002", ApartmentStatus.RENT)));

        UtilityGridResponse grid = service.grid(null);

        assertThat(grid.period()).isEqualTo("2026-12");
        assertThat(grid.rows()).extracting(UtilityGridResponse.Row::apartmentNumber).containsExactly("A0001", "A0002", "A0003");
        UtilityGridResponse.Row a1 = grid.rows().get(0);
        assertThat(a1.electricity()).isEqualTo(new UtilityGridResponse.Cell(31L, 350_000, "UNPAID"));
        assertThat(a1.water()).isNull();
        assertThat(a1.internet()).isEqualTo(new UtilityGridResponse.Cell(33L, 220_000, "PAID"));
        assertThat(grid.rows().get(1).electricity()).isNull();
        assertThat(grid.rows().get(2).water().amount()).isEqualTo(80_000);
    }

    @Test
    void gridRejectsBadPeriod() {
        assertThatThrownBy(() -> service.grid("2026-13"))
                .isInstanceOf(BusinessException.class).hasMessage("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12");
    }

    @Test
    void importRejectsFractionalAmountsAndPreservesThousands() throws Exception {
        byte[] file = excel(new Object[][]{
                {"Căn hộ", "Tiền điện", "Tiền nước", "Internet"},
                {"A0001", "80500.5", 80500.5, "1.200.000"},
                {"A0002", "80,500", "1.200,000", "80 500"},
        });
        UtilityBillSaveResponse result = service.importExcel(
                new MockMultipartFile("file", "test.xlsx", "application/octet-stream", file), "2026-12");
        assertThat(result.errors()).hasSize(3);
        assertThat(result.created()).isEqualTo(3);
        assertThat(result.totalAmount()).isEqualTo(1_361_000L);
    }

    @Test
    void importReadsExcelRowsWithFileRowNumbers() throws Exception {
        byte[] file = excel(new Object[][]{
                {"Căn hộ", "Tiền điện", "Tiền nước", "Internet"},
                {"A0001", 350000, "90.000", null},
                {null, null, null, null},
                {"A0002", null, "abc", 220000},
        });

        UtilityBillSaveResponse result = service.importExcel(
                new MockMultipartFile("file", "thu-ho.xlsx", "application/octet-stream", file), "2026-12");

        assertThat(result.created()).isEqualTo(3);
        assertThat(result.totalAmount()).isEqualTo(660_000L);
        assertThat(result.errors()).singleElement().satisfies(e -> {
            assertThat(e.row()).isEqualTo(4);
            assertThat(e.type()).isEqualTo(UtilityType.WATER);
            assertThat(e.message()).isEqualTo("Số tiền không hợp lệ: \"abc\"");
        });
    }

    @Test
    void importRejectsWrongFileOrHeader() throws Exception {
        assertThatThrownBy(() -> service.importExcel(
                new MockMultipartFile("file", "a.xlsx", "application/octet-stream", "not excel".getBytes()), "2026-12"))
                .isInstanceOf(BusinessException.class).hasMessageStartingWith("Không đọc được file");
        assertThatThrownBy(() -> service.importExcel(null, "2026-12"))
                .isInstanceOf(BusinessException.class).hasMessage("Vui lòng chọn file Excel (.xlsx)");

        byte[] noHeader = excel(new Object[][]{{"Mã căn", "Điện"}, {"A0001", 1}});
        assertThatThrownBy(() -> service.importExcel(
                new MockMultipartFile("file", "a.xlsx", "application/octet-stream", noHeader), "2026-12"))
                .isInstanceOf(BusinessException.class).hasMessageStartingWith("Dòng đầu của file phải là tiêu đề");
    }

    @Test
    void ensureUtilityFeesCreatesMissingOnes() {
        when(feeRepository.findBySystemFee(SystemFee.INTERNET)).thenReturn(Optional.empty());
        when(feeRepository.findByNameIgnoreCase("Internet (thu hộ)")).thenReturn(Optional.empty());

        service.ensureUtilityFees();

        ArgumentCaptor<Fee> saved = ArgumentCaptor.forClass(Fee.class);
        verify(feeRepository).save(saved.capture());
        assertThat(saved.getValue().getName()).isEqualTo("Internet (thu hộ)");
        assertThat(saved.getValue().getSystemFee()).isEqualTo(SystemFee.INTERNET);
        assertThat(saved.getValue().getUnitPrice()).isNull();
        assertThat(saved.getValue().isMandatory()).isTrue();
    }

    // ===================== Hỗ trợ =====================

    private void apartment(String number, ApartmentStatus status) {
        when(apartmentRepository.findByApartmentNumber(number)).thenReturn(apt(number, status));
    }

    private static Apartment apt(String number, ApartmentStatus status) {
        Apartment apartment = new Apartment();
        apartment.setApartmentNumber(number);
        apartment.setStatus(status);
        return apartment;
    }

    private static Item item(String apartment, UtilityType type, long amount) {
        return new Item(apartment, type, BigDecimal.valueOf(amount));
    }

    private static Bill bill(Long id, Long feeId, String apartment, long amount, BillStatus status) {
        Bill bill = new Bill();
        bill.setId(id);
        bill.setFeeId(feeId);
        bill.setApartmentNumber(apartment);
        bill.setBillingPeriod("2026-12");
        bill.setAmount((double) amount);
        bill.setStatus(status);
        return bill;
    }

    private static byte[] excel(Object[][] rows) throws Exception {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("Thu hộ");
            for (int r = 0; r < rows.length; r++) {
                Row row = sheet.createRow(r);
                for (int c = 0; c < rows[r].length; c++) {
                    Object value = rows[r][c];
                    if (value instanceof Number n) row.createCell(c).setCellValue(n.doubleValue());
                    else if (value != null) row.createCell(c).setCellValue(value.toString());
                }
            }
            workbook.write(out);
            return out.toByteArray();
        }
    }
}
