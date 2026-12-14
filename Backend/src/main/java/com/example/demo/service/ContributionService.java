package com.example.demo.service;

import com.example.demo.dto.contribution.ContributionCampaignResponse;
import com.example.demo.dto.contribution.ContributionRequest;
import com.example.demo.dto.contribution.ContributionResponse;
import com.example.demo.entity.Apartment;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.ApartmentStatus;
import com.example.demo.enums.FeeType;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import com.example.demo.repository.PaymentRepository.ContributionTotal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * US10 / issue #15: đợt đóng góp tự nguyện.
 * Đợt đóng góp là một khoản thu VOLUNTARY (tạo ở màn khoản thu); mỗi lần hộ góp là một dòng payments
 * không có hóa đơn (bill_id = NULL), nên hộ không góp không bị tính là nợ.
 */
@Service
@RequiredArgsConstructor
public class ContributionService {

    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PaymentRepository paymentRepository;
    private final FeeRepository feeRepository;
    private final ApartmentRepository apartmentRepository;

    /** Đồng hồ để xác định hôm nay; test thay bằng Clock.fixed. */
    Clock clock = Clock.systemDefaultZone();

    @Transactional
    public ContributionResponse record(ContributionRequest request, String collectedBy) {
        Fee fee = feeRepository.findById(request.getFeeId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đợt đóng góp có mã " + request.getFeeId()));
        if (fee.getFeeType() != FeeType.VOLUNTARY) {
            throw new BusinessException("\"" + fee.getName() + "\" là khoản thu bắt buộc, hãy ghi nhận theo hóa đơn ở màn Thu phí");
        }
        if (!fee.isActive()) {
            throw new BusinessException("Đợt đóng góp \"" + fee.getName() + "\" đã ngừng áp dụng");
        }
        LocalDate paidDate = request.getPaidDate();
        if (fee.getStartDate() != null && paidDate.isBefore(fee.getStartDate())) {
            throw new BusinessException("Ngày góp phải trong thời gian của đợt (từ " + fee.getStartDate().format(DATE_LABEL)
                    + (fee.getEndDate() == null ? "" : " đến " + fee.getEndDate().format(DATE_LABEL)) + ")");
        }
        if (fee.getEndDate() != null && paidDate.isAfter(fee.getEndDate())) {
            throw new BusinessException("Đợt đóng góp \"" + fee.getName() + "\" đã kết thúc ngày "
                    + fee.getEndDate().format(DATE_LABEL) + ", ngày góp không được sau ngày này");
        }

        String typed = request.getApartmentNumber().trim();
        Apartment apartment = apartmentRepository.findByApartmentNumber(typed);
        if (apartment == null) {
            throw new ResourceNotFoundException("Không tìm thấy căn hộ " + typed);
        }
        // MySQL so khớp không phân biệt hoa thường: "a0002" vẫn tìm ra A0002, nên lưu mã đúng như trong bảng căn hộ
        String apartmentNumber = apartment.getApartmentNumber();
        if (apartment.getStatus() == ApartmentStatus.VACANT) {
            throw new BusinessException("Căn hộ " + apartmentNumber + " đang trống, không có hộ để ghi nhận đóng góp");
        }

        Payment payment = new Payment();
        payment.setFeeId(fee.getId());
        payment.setBillId(null);
        payment.setApartmentNumber(apartmentNumber);
        payment.setPayerName(request.getPayerName().trim());
        payment.setAmount(request.getAmount());
        payment.setPaidDate(paidDate);
        payment.setCollectedBy(collectedBy);
        payment.setNote(request.getNote() == null || request.getNote().isBlank() ? null : request.getNote().trim());
        paymentRepository.save(payment);
        return toResponse(payment, fee.getName());
    }

    /** Hủy một lần góp nhập nhầm. Phiếu thu của hóa đơn thì phải hủy ở màn Thu phí. */
    @Transactional
    public void cancel(Long id) {
        Payment payment = paymentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khoản đóng góp có mã " + id));
        if (payment.getBillId() != null) {
            throw new BusinessException("Đây là phiếu thu của hóa đơn, hãy hủy ở màn Thu phí");
        }
        paymentRepository.delete(payment);
    }

    @Transactional(readOnly = true)
    public List<ContributionResponse> search(Long feeId, String apartmentNumber, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new BusinessException("Ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
        }
        List<Payment> contributions = paymentRepository.searchContributions(feeId, blankToNull(apartmentNumber), fromDate, toDate);
        Map<Long, String> names = feeRepository.findAllById(new HashSet<>(contributions.stream().map(Payment::getFeeId).toList()))
                .stream().collect(Collectors.toMap(Fee::getId, Fee::getName));
        return contributions.stream().map(p -> toResponse(p, names.get(p.getFeeId()))).toList();
    }

    /** Danh sách đợt đóng góp, mới nhất trước, kèm tổng tiền / số lần góp / số hộ đã góp. */
    @Transactional(readOnly = true)
    public List<ContributionCampaignResponse> campaigns() {
        Map<Long, ContributionTotal> totals = paymentRepository.contributionTotals().stream()
                .collect(Collectors.toMap(ContributionTotal::getFeeId, Function.identity()));
        LocalDate today = LocalDate.now(clock);
        return feeRepository.findByFeeTypeOrderByStartDateDescIdDesc(FeeType.VOLUNTARY).stream().map(fee -> {
            ContributionTotal total = totals.get(fee.getId());
            String status = status(fee, today);
            return new ContributionCampaignResponse(fee.getId(), fee.getName(), fee.getDescription(),
                    fee.getStartDate(), fee.getEndDate(), fee.isActive(), status, statusLabel(status),
                    total == null || total.getTotalAmount() == null ? 0 : Math.round(total.getTotalAmount()),
                    total == null ? 0 : total.getContributionCount(),
                    total == null ? 0 : total.getHouseholdCount());
        }).toList();
    }

    static String status(Fee fee, LocalDate today) {
        if (!fee.isActive()) {
            return "STOPPED";
        }
        if (fee.getStartDate() != null && today.isBefore(fee.getStartDate())) {
            return "UPCOMING";
        }
        if (fee.getEndDate() != null && today.isAfter(fee.getEndDate())) {
            return "ENDED";
        }
        return "ONGOING";
    }

    private static String statusLabel(String status) {
        return switch (status) {
            case "STOPPED" -> "Ngừng áp dụng";
            case "UPCOMING" -> "Chưa bắt đầu";
            case "ENDED" -> "Đã kết thúc";
            default -> "Đang diễn ra";
        };
    }

    private static ContributionResponse toResponse(Payment p, String feeName) {
        return new ContributionResponse(p.getId(), p.getFeeId(), feeName, p.getApartmentNumber(), p.getPayerName(),
                p.getAmount(), p.getPaidDate(), p.getCollectedBy(), p.getNote(), p.getCreatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
