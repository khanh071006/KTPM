package com.example.demo.service;

import com.example.demo.dto.fee.FeeConfigRequest;
import com.example.demo.dto.fee.FeeConfigResponse;
import com.example.demo.dto.fee.FeeRequest;
import com.example.demo.entity.Fee;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.enums.SystemFee;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Nghiệp vụ quản lý khoản thu (UC01 Tạo khoản thu, sửa, xóa, tìm kiếm) và cấu hình đơn giá. */
@Slf4j
@Service
@RequiredArgsConstructor
public class FeeService {

    private final FeeRepository feeRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;

    @Transactional(readOnly = true)
    public List<Fee> search(String keyword, FeeType feeType, Boolean active) {
        String normalized = (keyword == null || keyword.isBlank()) ? null : keyword.trim();
        return feeRepository.search(normalized, feeType, active);
    }

    @Transactional(readOnly = true)
    public Fee getById(Long id) {
        return feeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khoản thu có mã " + id));
    }

    /** Tạo khoản thu mới sau khi kiểm tra dữ liệu (bước 6–7 của đặc tả UC01). */
    @Transactional
    public Fee create(FeeRequest request) {
        String name = request.getName().trim();
        if (feeRepository.existsByNameIgnoreCase(name)) {
            throw new BusinessException("Tên khoản thu \"" + name + "\" đã tồn tại");
        }
        validate(request, null);

        Fee fee = new Fee();
        apply(fee, request);
        fee.setActive(request.getActive() == null || request.getActive());
        return feeRepository.save(fee);
    }

    @Transactional
    public Fee update(Long id, FeeRequest request) {
        Fee fee = getById(id);
        String name = request.getName().trim();
        if (feeRepository.existsByNameIgnoreCaseAndIdNot(name, id)) {
            throw new BusinessException("Tên khoản thu \"" + name + "\" đã tồn tại");
        }
        if (fee.getSystemFee() != null && !fee.getSystemFee().isAreaBased()) {
            // Phí gửi xe, thu hộ: chỉ đổi tên, mô tả, hạn nộp, ngừng / áp dụng lại; số tiền tính ở màn hình riêng
            checkOwnScreenFeeShape(fee, request);
            if (request.getDueDayOfMonth() == null) {
                throw new BusinessException("Vui lòng nhập ngày hạn nộp hằng tháng (từ 1 đến 28)");
            }
            apply(fee, request);
            fee.setUnitPrice(null);
            if (request.getActive() != null) {
                fee.setActive(request.getActive());
            }
            return feeRepository.save(fee);
        }
        if (fee.getSystemFee() != null) {
            checkSystemFeeShape(fee, request);
        }
        checkLockedOnceUsed(fee, request);
        validate(request, fee);

        apply(fee, request);
        if (request.getActive() != null) {
            fee.setActive(request.getActive());
        }
        return feeRepository.save(fee);
    }

    @Transactional
    public void delete(Long id) {
        Fee fee = getById(id);
        if (fee.getSystemFee() != null) {
            throw new BusinessException("Không thể xóa khoản thu hệ thống \"" + fee.getName() + "\". "
                    + (fee.getSystemFee().isAreaBased() ? "Hãy sửa đơn giá trong màn hình cấu hình"
                                                        : "Nếu không thu nữa, hãy chuyển sang ngừng áp dụng"));
        }
        if (billRepository.existsByFeeId(id) || paymentRepository.existsByFeeId(id)) {
            throw new BusinessException("Khoản thu \"" + fee.getName()
                    + "\" đã có hóa đơn hoặc khoản nộp nên không thể xóa. Hãy chuyển sang ngừng áp dụng");
        }
        feeRepository.delete(fee);
    }

    /**
     * Kiểm tra các ràng buộc liên quan nhiều trường.
     *
     * @param existing khoản thu đang sửa, null khi tạo mới
     */
    void validate(FeeRequest request, Fee existing) {
        boolean mandatory = request.getFeeType() == FeeType.MANDATORY;
        CalculationMethod method = request.getCalculationMethod();

        if (method == CalculationMethod.FREE_AMOUNT) {
            if (mandatory) {
                throw new BusinessException("Khoản thu bắt buộc phải có đơn giá, không thể để hộ tự nhập số tiền");
            }
        } else if (request.getUnitPrice() == null) {
            throw new BusinessException("Vui lòng nhập đơn giá");
        }

        // Khoản cũ có đơn giá vượt trần (tạo trước khi có quy tắc) vẫn ngừng áp dụng / sửa chỗ khác được
        boolean priceChanged = existing == null || !Objects.equals(existing.getUnitPrice(), request.getUnitPrice());
        if (priceChanged && request.getUnitPrice() != null) {
            checkUnitPriceCap(method, request.getUnitPrice());
        }

        if (mandatory && request.getCycle() == FeeCycle.MONTHLY && request.getDueDayOfMonth() == null) {
            throw new BusinessException("Vui lòng nhập ngày hạn nộp hằng tháng (từ 1 đến 28)");
        }
        if (mandatory && request.getCycle() == FeeCycle.ONE_TIME && request.getEndDate() == null) {
            throw new BusinessException("Vui lòng nhập hạn nộp");
        }

        // Quỹ cũ tạo trước khi có quy tắc này có thể thiếu ngày: vẫn cho ngừng áp dụng mà không bắt nhập bổ sung
        boolean stopping = existing != null && Boolean.FALSE.equals(request.getActive());
        if (!mandatory && !stopping && (request.getStartDate() == null || request.getEndDate() == null)) {
            throw new BusinessException("Đợt đóng góp tự nguyện cần có ngày bắt đầu và ngày kết thúc");
        }

        LocalDate start = request.getStartDate();
        LocalDate end = request.getEndDate();
        if (start != null && end != null && end.isBefore(start)) {
            throw new BusinessException("Hạn nộp / ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
        }
        boolean endDateChanged = existing == null || !Objects.equals(existing.getEndDate(), end);
        if (end != null && endDateChanged && end.isBefore(LocalDate.now())) {
            throw new BusinessException("Hạn nộp / ngày kết thúc không được ở trong quá khứ");
        }

        if (existing != null && existing.getSystemFee() != null) {
            checkSystemFeePrice(existing.getSystemFee(), request.getUnitPrice());
        }
    }

    // ===================== Cấu hình đơn giá (US04 / issue #9) =====================

    /** Đơn giá hiện tại của phí dịch vụ hoặc phí quản lý (đ/m²/tháng). */
    @Transactional(readOnly = true)
    public long getSystemFeePrice(SystemFee systemFee) {
        return getSystemFee(systemFee).getUnitPrice();
    }

    @Transactional(readOnly = true)
    public FeeConfigResponse getConfig() {
        return toConfig(getSystemFee(SystemFee.SERVICE), getSystemFee(SystemFee.MANAGEMENT));
    }

    /** Cập nhật đơn giá phí dịch vụ và phí quản lý; sai khung thì không lưu gì cả. */
    @Transactional
    public FeeConfigResponse updateConfig(FeeConfigRequest request) {
        checkSystemFeePrice(SystemFee.SERVICE, request.getServiceFeePerM2());
        checkSystemFeePrice(SystemFee.MANAGEMENT, request.getManagementFeePerM2());

        Fee service = getSystemFee(SystemFee.SERVICE);
        Fee management = getSystemFee(SystemFee.MANAGEMENT);
        service.setUnitPrice(request.getServiceFeePerM2());
        management.setUnitPrice(request.getManagementFeePerM2());
        return toConfig(feeRepository.save(service), feeRepository.save(management));
    }

    /**
     * Tạo hai khoản thu hệ thống nếu chưa có. Nếu đã có khoản thu trùng tên do người dùng tạo
     * thì dùng lại khoản đó, và sửa đơn giá về mặc định nếu đang nằm ngoài khung quy định.
     */
    @Transactional
    public void ensureSystemFees() {
        ensureSystemFee(SystemFee.SERVICE, "Phí dịch vụ", FeeRules.DEFAULT_SERVICE_FEE,
                "Phí dịch vụ chung cư, tính theo diện tích căn hộ");
        ensureSystemFee(SystemFee.MANAGEMENT, "Phí quản lý", FeeRules.DEFAULT_MANAGEMENT_FEE,
                "Phí quản lý vận hành chung cư, tính theo diện tích căn hộ");
    }

    private void ensureSystemFee(SystemFee systemFee, String name, long defaultPrice, String description) {
        if (feeRepository.findBySystemFee(systemFee).isPresent()) {
            return;
        }
        Fee fee = feeRepository.findByNameIgnoreCase(name).orElseGet(Fee::new);
        boolean priceValid = systemFee == SystemFee.SERVICE
                ? FeeRules.isValidServiceFee(fee.getUnitPrice())
                : FeeRules.isValidManagementFee(fee.getUnitPrice());
        if (fee.getId() != null && !priceValid) {
            log.warn("Khoản thu \"{}\" có đơn giá {} ngoài khung quy định, đặt lại thành {}",
                    fee.getName(), fee.getUnitPrice(), defaultPrice);
        }

        fee.setName(fee.getId() == null ? name : fee.getName());
        fee.setSystemFee(systemFee);
        fee.setFeeType(FeeType.MANDATORY);
        fee.setCalculationMethod(CalculationMethod.PER_M2);
        fee.setCycle(FeeCycle.MONTHLY);
        fee.setUnitPrice(priceValid ? fee.getUnitPrice() : defaultPrice);
        if (fee.getDueDayOfMonth() == null) {
            fee.setDueDayOfMonth(FeeRules.DEFAULT_DUE_DAY);
        }
        if (fee.getDescription() == null) {
            fee.setDescription(description);
        }
        fee.setActive(true);
        feeRepository.save(fee);
    }

    private Fee getSystemFee(SystemFee systemFee) {
        return feeRepository.findBySystemFee(systemFee).orElseThrow(() -> new ResourceNotFoundException(
                "Chưa có khoản thu hệ thống " + systemFee + ", hãy khởi động lại backend để tạo"));
    }

    /** Phí dịch vụ / phí quản lý luôn là khoản bắt buộc, tính theo m², thu hằng tháng. */
    private void checkSystemFeeShape(Fee fee, FeeRequest request) {
        if (request.getFeeType() != FeeType.MANDATORY
                || request.getCalculationMethod() != CalculationMethod.PER_M2
                || request.getCycle() != FeeCycle.MONTHLY) {
            throw new BusinessException("Khoản thu hệ thống \"" + fee.getName()
                    + "\" luôn là khoản bắt buộc, tính theo m² và thu hằng tháng");
        }
    }

    /** Khoản thu hệ thống có màn hình riêng (phí gửi xe, thu hộ): giữ nguyên bắt buộc, cố định, hằng tháng, không đơn giá. */
    private void checkOwnScreenFeeShape(Fee fee, FeeRequest request) {
        if (request.getFeeType() != FeeType.MANDATORY
                || request.getCalculationMethod() != CalculationMethod.FIXED
                || request.getCycle() != FeeCycle.MONTHLY
                || request.getUnitPrice() != null) {
            String amountRule = fee.getSystemFee() == SystemFee.PARKING
                    ? "đơn giá theo loại xe (xe máy " + FeeRules.money(FeeRules.PARKING_MOTORBIKE_PRICE) + " đ, ô tô "
                            + FeeRules.money(FeeRules.PARKING_CAR_PRICE) + " đ)"
                    : "số tiền nhập theo từng căn ở màn Thu hộ";
            throw new BusinessException("Khoản thu hệ thống \"" + fee.getName() + "\" luôn là khoản bắt buộc thu hằng tháng, "
                    + amountRule + ", không sửa cách tính hay đơn giá ở đây");
        }
    }

    /**
     * Khoản thu đã có hóa đơn hoặc khoản nộp thì không được đổi loại, kỳ thu, cách tính:
     * các hóa đơn / khoản nộp cũ được tạo theo những thuộc tính này, đổi đi thì số liệu thống kê không còn đúng.
     */
    private void checkLockedOnceUsed(Fee fee, FeeRequest request) {
        List<String> changes = new ArrayList<>();
        if (fee.getFeeType() != request.getFeeType()) {
            changes.add("loại khoản thu (" + label(fee.getFeeType()) + " → " + label(request.getFeeType()) + ")");
        }
        if (fee.getCycle() != request.getCycle()) {
            changes.add("kỳ thu (" + label(fee.getCycle()) + " → " + label(request.getCycle()) + ")");
        }
        if (fee.getCalculationMethod() != request.getCalculationMethod()) {
            changes.add("cách tính (" + label(fee.getCalculationMethod()) + " → "
                    + label(request.getCalculationMethod()) + ")");
        }
        if (changes.isEmpty()) {
            return;
        }
        if (billRepository.existsByFeeId(fee.getId()) || paymentRepository.existsByFeeId(fee.getId())) {
            throw new BusinessException("Khoản thu \"" + fee.getName() + "\" đã có hóa đơn hoặc khoản nộp nên không đổi được "
                    + String.join(", ", changes) + ". Nếu cần, hãy ngừng áp dụng khoản này và tạo khoản thu mới");
        }
    }

    private static String label(FeeType type) {
        if (type == null) return "trống";
        return type == FeeType.MANDATORY ? "bắt buộc" : "tự nguyện";
    }

    private static String label(FeeCycle cycle) {
        if (cycle == null) return "trống";
        return cycle == FeeCycle.MONTHLY ? "hằng tháng" : "một lần";
    }

    private static String label(CalculationMethod method) {
        if (method == null) return "trống";
        return switch (method) {
            case PER_M2 -> "theo m²";
            case FIXED -> "cố định";
            case FREE_AMOUNT -> "hộ tự nhập số tiền";
        };
    }

    private static void checkUnitPriceCap(CalculationMethod method, long price) {
        if (method == CalculationMethod.PER_M2 && price > FeeRules.UNIT_PRICE_PER_M2_MAX) {
            throw new BusinessException("Đơn giá theo m² tối đa " + FeeRules.money(FeeRules.UNIT_PRICE_PER_M2_MAX)
                    + " đ/m², hãy kiểm tra lại số đã nhập");
        }
        if (method == CalculationMethod.FIXED && price > FeeRules.UNIT_PRICE_FIXED_MAX) {
            throw new BusinessException("Đơn giá cố định tối đa " + FeeRules.money(FeeRules.UNIT_PRICE_FIXED_MAX)
                    + " đ/hộ, hãy kiểm tra lại số đã nhập");
        }
    }

    /** Kiểm tra khung giá: phí dịch vụ 2.500–16.500, phí quản lý tối thiểu 7.000 (đ/m²/tháng). */
    void checkSystemFeePrice(SystemFee systemFee, Long price) {
        if (systemFee == SystemFee.SERVICE && !FeeRules.isValidServiceFee(price)) {
            throw new BusinessException("Đơn giá phí dịch vụ phải từ " + FeeRules.money(FeeRules.SERVICE_FEE_MIN)
                    + " đến " + FeeRules.money(FeeRules.SERVICE_FEE_MAX) + " đ/m²/tháng");
        }
        if (systemFee == SystemFee.MANAGEMENT && !FeeRules.isValidManagementFee(price)) {
            throw new BusinessException("Đơn giá phí quản lý tối thiểu "
                    + FeeRules.money(FeeRules.MANAGEMENT_FEE_MIN) + " đ/m²/tháng");
        }
    }

    private static FeeConfigResponse toConfig(Fee service, Fee management) {
        return new FeeConfigResponse(service.getId(), service.getUnitPrice(),
                management.getId(), management.getUnitPrice(),
                FeeRules.SERVICE_FEE_MIN, FeeRules.SERVICE_FEE_MAX, FeeRules.MANAGEMENT_FEE_MIN);
    }

    private void apply(Fee fee, FeeRequest request) {
        fee.setName(request.getName().trim());
        fee.setFeeType(request.getFeeType());
        fee.setCalculationMethod(request.getCalculationMethod());
        fee.setUnitPrice(request.getCalculationMethod() == CalculationMethod.FREE_AMOUNT ? null : request.getUnitPrice());
        fee.setCycle(request.getCycle());
        fee.setDueDayOfMonth(request.getCycle() == FeeCycle.MONTHLY ? request.getDueDayOfMonth() : null);
        fee.setStartDate(request.getStartDate());
        fee.setEndDate(request.getEndDate());
        fee.setDescription(request.getDescription() == null ? null : request.getDescription().trim());
    }
}
