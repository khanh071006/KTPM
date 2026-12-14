package com.example.demo.service;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/** US03 / issue #8: tạo hóa đơn hàng loạt cho các căn hộ theo khoản thu và kỳ. */
@Service
@RequiredArgsConstructor
public class BillGenerationService {

    /** Kỳ thu của khoản thu một đợt (mỗi căn hộ chỉ một hóa đơn). */
    public static final String ONE_TIME_PERIOD = "ONCE";

    private static final DateTimeFormatter PERIOD_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final DateTimeFormatter PERIOD_LABEL = DateTimeFormatter.ofPattern("MM/yyyy");
    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final FeeService feeService;
    private final FeeRepository feeRepository;
    private final BillRepository billRepository;
    private final ApartmentRepository apartmentRepository;
    private final BillService billService;

    /** Đồng hồ để xác định tháng hiện tại; test thay bằng Clock.fixed. */
    Clock clock = Clock.systemDefaultZone();

    /**
     * Tạo hóa đơn của một khoản thu bắt buộc cho mọi căn hộ đang có người ở.
     * Căn hộ đã có hóa đơn của khoản thu này trong kỳ thì bỏ qua (không tạo trùng).
     *
     * @param period kỳ thu dạng yyyy-MM với khoản thu hằng tháng, bỏ trống thì lấy tháng hiện tại;
     *               khoản thu một đợt bỏ qua tham số này
     */
    @Transactional
    public BillGenerationResponse generate(Long feeId, String period) {
        Fee fee = feeService.getById(feeId);
        checkCanGenerate(fee);
        String billingPeriod = resolvePeriod(fee, period);
        LocalDate dueDate = dueDate(fee, billingPeriod);

        Set<String> alreadyBilled = billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(fee.getId(), billingPeriod);
        List<Apartment> apartments = apartmentRepository.findByStatusNotOrderByApartmentNumberAsc(ApartmentStatus.VACANT);

        Set<String> laterArrivals = ONE_TIME_PERIOD.equals(billingPeriod) ? Set.of() :
                apartmentRepository.movedInAfter(YearMonth.parse(billingPeriod).atEndOfMonth());
        int skipped = 0;
        int created = 0;
        long total = 0;
        List<String> existing = new ArrayList<>();
        List<String> missingArea = new ArrayList<>();
        for (Apartment apartment : apartments) {
            if (laterArrivals.contains(apartment.getApartmentNumber())) {
                skipped++;
                continue;
            }
            if (alreadyBilled.contains(apartment.getApartmentNumber())) {
                existing.add(apartment.getApartmentNumber());
                continue;
            }
            Long amount = amountFor(fee, apartment);
            if (amount == null) {
                missingArea.add(apartment.getApartmentNumber());
                continue;
            }
            billService.saveNewBill(newBill(fee, billingPeriod, apartment, amount, dueDate), apartment);
            created++;
            total += amount;
        }

        return new BillGenerationResponse(fee.getId(), fee.getName(), billingPeriod, dueDate,
                created, total, existing, missingArea,
                summary(created, existing.size(), missingArea.size(), apartments.isEmpty())
                        + (skipped == 0 ? "" : ". Bỏ qua " + skipped + " hộ chuyển đến sau kỳ thu"));
    }

    /**
     * Hóa đơn phí dịch vụ và phí quản lý của tháng hiện tại khi căn hộ có cư dân đầu tiên.
     * Giữ hạn nộp như luồng cũ (10 ngày kể từ hôm nay); nếu kỳ này đã có hóa đơn thì bỏ qua.
     */
    @Transactional
    public void createMoveInBills(Apartment apartment) {
        String period = YearMonth.now(clock).format(PERIOD_FORMAT);
        LocalDate dueDate = LocalDate.now(clock).plusDays(FeeRules.LATE_BILL_DUE_DAYS);
        for (SystemFee systemFee : SystemFee.values()) {
            if (!systemFee.isAreaBased()) {
                continue; // phí gửi xe, thu hộ: có màn hình tạo hóa đơn riêng
            }
            Fee fee = feeRepository.findBySystemFee(systemFee).orElse(null);
            if (fee == null || !fee.isActive()
                    || billRepository.existsByFeeIdAndBillingPeriodAndApartmentNumber(fee.getId(), period, apartment.getApartmentNumber())) {
                continue;
            }
            Long amount = amountFor(fee, apartment);
            if (amount != null) {
                billService.saveNewBill(newBill(fee, period, apartment, amount, dueDate), apartment);
            }
        }
    }

    // ===================== Quy tắc =====================

    private void checkCanGenerate(Fee fee) {
        if (fee.getSystemFee() != null && !fee.getSystemFee().isAreaBased()) {
            throw new BusinessException("Hóa đơn \"" + fee.getName() + "\" không tạo ở đây: "
                    + fee.getSystemFee().getOwnScreenHint());
        }
        if (fee.getFeeType() != FeeType.MANDATORY) {
            throw new BusinessException("Khoản thu tự nguyện không tạo hóa đơn, hộ đóng góp bao nhiêu thì ghi nhận bấy nhiêu");
        }
        if (!fee.isActive()) {
            throw new BusinessException("Khoản thu \"" + fee.getName() + "\" đã ngừng áp dụng");
        }
        if (fee.getUnitPrice() == null || fee.getCalculationMethod() == CalculationMethod.FREE_AMOUNT) {
            throw new BusinessException("Khoản thu \"" + fee.getName() + "\" chưa có đơn giá");
        }
    }

    /** Kỳ thu lưu trong bills.billing_period: yyyy-MM (hằng tháng) hoặc ONCE (một đợt). */
    public String resolvePeriod(Fee fee, String period) {
        if (fee.getCycle() == FeeCycle.ONE_TIME) {
            return ONE_TIME_PERIOD;
        }
        YearMonth current = YearMonth.now(clock);
        YearMonth month;
        if (period == null || period.isBlank()) {
            month = current;
        } else {
            try {
                month = YearMonth.parse(period.trim(), PERIOD_FORMAT);
            } catch (DateTimeParseException e) {
                throw new BusinessException("Kỳ thu phải có dạng yyyy-MM, ví dụ 2026-12");
            }
        }
        if (fee.getStartDate() != null && month.atEndOfMonth().isBefore(fee.getStartDate())) {
            throw new BusinessException("Kỳ " + month.format(PERIOD_LABEL) + " trước ngày bắt đầu thu ("
                    + fee.getStartDate().format(DATE_LABEL) + ")");
        }
        if (fee.getEndDate() != null && month.atDay(1).isAfter(fee.getEndDate())) {
            throw new BusinessException("Kỳ " + month.format(PERIOD_LABEL) + " sau ngày kết thúc thu ("
                    + fee.getEndDate().format(DATE_LABEL) + ")");
        }
        YearMonth earliest = current.minusMonths(FeeRules.BILLING_MONTHS_BACK);
        YearMonth latest = current.plusMonths(FeeRules.BILLING_MONTHS_AHEAD);
        if (month.isBefore(earliest) || month.isAfter(latest)) {
            throw new BusinessException("Chỉ tạo được hóa đơn cho kỳ từ " + earliest.format(PERIOD_LABEL)
                    + " đến " + latest.format(PERIOD_LABEL) + " (tối đa " + FeeRules.BILLING_MONTHS_BACK
                    + " tháng trước và " + FeeRules.BILLING_MONTHS_AHEAD + " tháng sau)");
        }
        return month.format(PERIOD_FORMAT);
    }

    /**
     * Hạn nộp: ngày due_day_of_month của tháng thuộc kỳ, hoặc end_date với khoản một đợt.
     * Nếu ngày đó đã qua lúc tạo (tạo muộn hoặc tạo bù) thì cho hộ thêm LATE_BILL_DUE_DAYS ngày tính từ hôm nay,
     * để hóa đơn không bị quá hạn ngay khi vừa tạo.
     */
    public LocalDate dueDate(Fee fee, String billingPeriod) {
        LocalDate regular;
        if (ONE_TIME_PERIOD.equals(billingPeriod)) {
            regular = fee.getEndDate();
        } else {
            int day = fee.getDueDayOfMonth() != null ? fee.getDueDayOfMonth() : FeeRules.DEFAULT_DUE_DAY;
            regular = YearMonth.parse(billingPeriod, PERIOD_FORMAT).atDay(day);
        }
        LocalDate today = LocalDate.now(clock);
        if (regular == null || regular.isBefore(today)) {
            return today.plusDays(FeeRules.LATE_BILL_DUE_DAYS);
        }
        return regular;
    }

    /** Số tiền làm tròn đến đồng; null nếu tính theo m² mà căn hộ chưa có diện tích. */
    Long amountFor(Fee fee, Apartment apartment) {
        if (fee.getCalculationMethod() == CalculationMethod.FIXED) {
            return fee.getUnitPrice();
        }
        Double area = apartment.getArea();
        if (area == null || area <= 0) {
            return null;
        }
        return Math.round(area * fee.getUnitPrice());
    }

    /** Loại hóa đơn: dịch vụ → SERVICE_COST, quản lý → FIXED_COST, gửi xe → PARKING, còn lại → OTHER. */
    static BillType billTypeOf(Fee fee) {
        if (fee.getSystemFee() == SystemFee.SERVICE) {
            return BillType.SERVICE_COST;
        }
        if (fee.getSystemFee() == SystemFee.MANAGEMENT) {
            return BillType.FIXED_COST;
        }
        if (fee.getSystemFee() == SystemFee.PARKING) {
            return BillType.PARKING;
        }
        return BillType.OTHER;
    }

    private static Bill newBill(Fee fee, String billingPeriod, Apartment apartment, long amount, LocalDate dueDate) {
        Bill bill = new Bill();
        bill.setFeeId(fee.getId());
        bill.setBillingPeriod(billingPeriod);
        bill.setApartmentNumber(apartment.getApartmentNumber());
        bill.setBillType(billTypeOf(fee));
        bill.setAmount((double) amount);
        bill.setDueDate(dueDate);
        bill.setStatus(BillStatus.UNPAID);
        String periodLabel = ONE_TIME_PERIOD.equals(billingPeriod) ? ""
                : " tháng " + YearMonth.parse(billingPeriod, PERIOD_FORMAT).format(PERIOD_LABEL);
        bill.setDescription(fee.getName() + periodLabel + " - căn hộ " + apartment.getApartmentNumber());
        return bill;
    }

    private static String summary(int created, int existing, int missingArea, boolean noApartment) {
        if (noApartment) {
            return "Không có căn hộ nào đang có người ở";
        }
        if (created == 0 && missingArea == 0) {
            return "Không có hóa đơn mới: cả " + existing + " căn hộ đã có hóa đơn kỳ này";
        }
        StringBuilder sb = new StringBuilder("Đã tạo " + created + " hóa đơn");
        if (existing > 0) {
            sb.append(", bỏ qua ").append(existing).append(" căn hộ đã có hóa đơn kỳ này");
        }
        if (missingArea > 0) {
            sb.append(", bỏ qua ").append(missingArea).append(" căn hộ chưa có diện tích");
        }
        return sb.toString();
    }
}
