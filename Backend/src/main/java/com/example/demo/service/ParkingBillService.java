package com.example.demo.service;

import com.example.demo.dto.bill.BillGenerationResponse;
import com.example.demo.dto.vehicle.ParkingFeeResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Vehicle;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.enums.VehicleType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.VehicleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;

/**
 * Issue #20: phí gửi xe hằng tháng. Mỗi hộ có xe nhận một hóa đơn thuộc khoản thu hệ thống "Phí gửi xe",
 * số tiền = số xe máy × 70.000 + số ô tô × 1.200.000. Hóa đơn có fee_id nên thu ở màn Thu phí,
 * vào thống kê, lịch sử nộp tiền và danh sách hộ chưa nộp như các khoản bắt buộc khác.
 */
@Service
@RequiredArgsConstructor
public class ParkingBillService {

    public static final String FEE_NAME = "Phí gửi xe";
    private static final DateTimeFormatter PERIOD_LABEL = DateTimeFormatter.ofPattern("MM/yyyy");

    private final FeeRepository feeRepository;
    private final VehicleRepository vehicleRepository;
    private final ApartmentRepository apartmentRepository;
    private final BillRepository billRepository;
    private final BillGenerationService billGenerationService;
    private final BillService billService;

    /**
     * Khi khởi động: tạo khoản thu hệ thống "Phí gửi xe" nếu chưa có. Đơn giá để trống vì có hai mức
     * theo loại xe (lưu trong FeeRules); màn Khoản thu vì vậy ẩn nút "Tạo hóa đơn" chung của khoản này.
     */
    @Transactional
    public void ensureParkingFee() {
        if (feeRepository.findBySystemFee(SystemFee.PARKING).isPresent()) {
            return;
        }
        // Tên "Phí gửi xe" đã bị một khoản tạo tay dùng thì không chiếm khoản đó (có thể đã có hóa đơn)
        String name = feeRepository.findByNameIgnoreCase(FEE_NAME).isPresent() ? FEE_NAME + " (hệ thống)" : FEE_NAME;
        Fee fee = new Fee();
        fee.setName(name);
        fee.setSystemFee(SystemFee.PARKING);
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(CalculationMethod.FIXED);
        fee.setUnitPrice(null);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setDueDayOfMonth(FeeRules.DEFAULT_DUE_DAY);
        fee.setDescription("Xe máy " + FeeRules.money(FeeRules.PARKING_MOTORBIKE_PRICE) + " đ/xe/tháng, ô tô "
                + FeeRules.money(FeeRules.PARKING_CAR_PRICE) + " đ/xe/tháng. Tạo hóa đơn ở màn Phương tiện.");
        fee.setActive(true);
        feeRepository.save(fee);
    }

    @Transactional(readOnly = true)
    public ParkingFeeResponse summary() {
        Fee fee = getParkingFee();
        List<Vehicle> vehicles = vehicleRepository.findAll();
        long motorbikes = count(vehicles, VehicleType.XE_MAY);
        long cars = count(vehicles, VehicleType.O_TO);
        long households = vehicles.stream().map(Vehicle::getApartmentNumber).distinct().count();
        return new ParkingFeeResponse(fee.getId(), fee.getName(),
                FeeRules.PARKING_MOTORBIKE_PRICE, FeeRules.PARKING_CAR_PRICE,
                motorbikes, cars, households, amount(motorbikes, cars));
    }

    /**
     * Tạo hóa đơn phí gửi xe của một kỳ cho mọi hộ đang ở có xe. Quy tắc kỳ thu, hạn nộp và chống trùng
     * giống nút "Tạo hóa đơn" của các khoản thu khác; số xe đếm tại thời điểm tạo.
     *
     * @param period yyyy-MM, bỏ trống thì lấy tháng hiện tại
     */
    @Transactional
    public BillGenerationResponse generate(String period) {
        Fee fee = getParkingFee();
        if (!fee.isActive()) {
            throw new BusinessException("Khoản thu \"" + fee.getName() + "\" đã ngừng áp dụng");
        }
        String billingPeriod = billGenerationService.resolvePeriod(fee, period);
        LocalDate dueDate = billGenerationService.dueDate(fee, billingPeriod);

        Map<String, List<Vehicle>> byApartment = vehicleRepository.findAllByOrderByApartmentNumberAscLicensePlateAsc()
                .stream().collect(Collectors.groupingBy(Vehicle::getApartmentNumber, TreeMap::new, Collectors.toList()));
        Set<String> alreadyBilled = billRepository.findApartmentNumbersByFeeIdAndBillingPeriod(fee.getId(), billingPeriod);

        Set<String> laterArrivals = apartmentRepository.movedInAfter(YearMonth.parse(billingPeriod).atEndOfMonth());
        int skipped = 0;
        int created = 0;
        long total = 0;
        int vacant = 0;
        List<String> existing = new ArrayList<>();
        for (Map.Entry<String, List<Vehicle>> entry : byApartment.entrySet()) {
            Apartment apartment = apartmentRepository.findByApartmentNumber(entry.getKey());
            if (apartment == null || apartment.getStatus() == ApartmentStatus.VACANT) {
                vacant++; // hộ đã chuyển đi nhưng chưa xóa xe: không thu
                continue;
            }
            if (laterArrivals.contains(entry.getKey())) {
                skipped++;
                continue;
            }
            if (alreadyBilled.contains(apartment.getApartmentNumber())) {
                existing.add(apartment.getApartmentNumber());
                continue;
            }
            long motorbikes = count(entry.getValue(), VehicleType.XE_MAY);
            long cars = count(entry.getValue(), VehicleType.O_TO);
            long amount = amount(motorbikes, cars);
            billService.saveNewBill(newBill(fee, billingPeriod, apartment, motorbikes, cars, amount, dueDate), apartment);
            created++;
            total += amount;
        }

        return new BillGenerationResponse(fee.getId(), fee.getName(), billingPeriod, dueDate, created, total,
                existing, List.of(), summary(created, existing.size(), vacant, byApartment.isEmpty())
                        + (skipped == 0 ? "" : ". Bỏ qua " + skipped + " hộ chuyển đến sau kỳ thu"));
    }

    private Fee getParkingFee() {
        return feeRepository.findBySystemFee(SystemFee.PARKING).orElseThrow(() -> new ResourceNotFoundException(
                "Chưa có khoản thu \"" + FEE_NAME + "\", hãy khởi động lại backend để tạo"));
    }

    static long amount(long motorbikes, long cars) {
        return motorbikes * FeeRules.PARKING_MOTORBIKE_PRICE + cars * FeeRules.PARKING_CAR_PRICE;
    }

    private static long count(List<Vehicle> vehicles, VehicleType type) {
        return vehicles.stream().filter(v -> v.getType() == type).count();
    }

    private static Bill newBill(Fee fee, String billingPeriod, Apartment apartment,
                                long motorbikes, long cars, long amount, LocalDate dueDate) {
        Bill bill = new Bill();
        bill.setFeeId(fee.getId());
        bill.setBillingPeriod(billingPeriod);
        bill.setApartmentNumber(apartment.getApartmentNumber());
        bill.setBillType(BillType.PARKING);
        bill.setAmount((double) amount);
        bill.setDueDate(dueDate);
        bill.setStatus(BillStatus.UNPAID);
        List<String> parts = new ArrayList<>();
        if (motorbikes > 0) parts.add(motorbikes + " xe máy");
        if (cars > 0) parts.add(cars + " ô tô");
        bill.setDescription(fee.getName() + " tháng " + YearMonth.parse(billingPeriod).format(PERIOD_LABEL)
                + " - căn hộ " + apartment.getApartmentNumber() + " (" + String.join(", ", parts) + ")");
        return bill;
    }

    private static String summary(int created, int existing, int vacant, boolean noVehicle) {
        if (noVehicle) {
            return "Chưa có hộ nào đăng ký phương tiện";
        }
        if (created == 0 && vacant == 0) {
            return "Không có hóa đơn mới: cả " + existing + " căn hộ có xe đã có hóa đơn kỳ này";
        }
        StringBuilder sb = new StringBuilder("Đã tạo " + created + " hóa đơn");
        if (existing > 0) {
            sb.append(", bỏ qua ").append(existing).append(" căn hộ đã có hóa đơn kỳ này");
        }
        if (vacant > 0) {
            sb.append(", bỏ qua ").append(vacant).append(" căn hộ đang trống nhưng còn xe đăng ký");
        }
        return sb.toString();
    }
}
