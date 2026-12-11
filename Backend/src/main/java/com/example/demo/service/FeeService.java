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
        if (fee.getSystemFee() != null) {
            checkSystemFeeShape(fee, request);
        }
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
            throw new BusinessException("Không thể xóa khoản thu hệ thống \"" + fee.getName()
                    + "\". Hãy sửa đơn giá trong màn hình cấu hình");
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

        if (mandatory && request.getCycle() == FeeCycle.MONTHLY && request.getDueDayOfMonth() == null) {
            throw new BusinessException("Vui lòng nhập ngày hạn nộp hằng tháng (từ 1 đến 28)");
        }
        if (mandatory && request.getCycle() == FeeCycle.ONE_TIME && request.getEndDate() == null) {
            throw new BusinessException("Vui lòng nhập hạn nộp");
        }

        if (!mandatory && (request.getStartDate() == null || request.getEndDate() == null)) {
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
