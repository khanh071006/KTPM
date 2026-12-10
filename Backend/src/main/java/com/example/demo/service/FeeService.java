package com.example.demo.service;

import com.example.demo.dto.fee.FeeRequest;
import com.example.demo.entity.Fee;
import com.example.demo.enums.CalculationMethod;
import com.example.demo.enums.FeeCycle;
import com.example.demo.enums.FeeType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.FeeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

/** Nghiệp vụ quản lý khoản thu (UC01 Tạo khoản thu, sửa, xóa, tìm kiếm). */
@Service
@RequiredArgsConstructor
public class FeeService {

    private final FeeRepository feeRepository;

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
        if (fee.getSystemFee() != null && request.getFeeType() != FeeType.MANDATORY) {
            throw new BusinessException("Khoản thu hệ thống \"" + fee.getName() + "\" luôn là khoản bắt buộc");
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

        LocalDate start = request.getStartDate();
        LocalDate end = request.getEndDate();
        if (start != null && end != null && end.isBefore(start)) {
            throw new BusinessException("Hạn nộp / ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
        }
        boolean endDateChanged = existing == null || !Objects.equals(existing.getEndDate(), end);
        if (end != null && endDateChanged && end.isBefore(LocalDate.now())) {
            throw new BusinessException("Hạn nộp / ngày kết thúc không được ở trong quá khứ");
        }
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
