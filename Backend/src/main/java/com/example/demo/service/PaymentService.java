package com.example.demo.service;

import com.example.demo.dto.payment.PaymentRequest;
import com.example.demo.dto.payment.PaymentResponse;
import com.example.demo.dto.payment.UnpaidBillResponse;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.enums.BillStatus;
import com.example.demo.exception.BusinessException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;
import java.time.format.DateTimeFormatter;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/** US05 / issue #10: ghi nhận hộ nộp tiền cho hóa đơn khoản thu bắt buộc (nộp đủ một lần). */
@Service
@RequiredArgsConstructor
public class PaymentService {

    private static final DateTimeFormatter DATE_LABEL = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    private final PaymentRepository paymentRepository;
    private final BillRepository billRepository;
    private final FeeRepository feeRepository;

    /**
     * Ghi nhận nộp tiền: tạo khoản nộp và chuyển hóa đơn sang Đã nộp trong cùng một giao dịch.
     *
     * @param collectedBy tài khoản Ban quản trị đang đăng nhập
     */
    @Transactional
    public PaymentResponse record(PaymentRequest request, String collectedBy) {
        Bill bill = billRepository.findByIdForUpdate(request.getBillId())
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy hóa đơn có mã " + request.getBillId()));
        if (bill.getFeeId() == null) {
            throw new BusinessException("Hóa đơn này không thuộc khoản thu nào (hóa đơn tạo tay kiểu cũ), "
                    + "không ghi nhận ở màn hình thu phí được");
        }
        paymentRepository.findByBillId(bill.getId()).ifPresent(paid -> {
            throw new BusinessException("Hóa đơn đã được nộp ngày " + paid.getPaidDate().format(DATE_LABEL)
                    + " (người nộp: " + paid.getPayerName() + "), không thể nộp lần hai");
        });
        if (bill.isPaid()) {
            throw new BusinessException("Hóa đơn đã ở trạng thái Đã nộp, không thể nộp lần hai");
        }
        if (bill.isTransferPending() && !"TRANSFER".equals(request.getMethod())) {
            throw new BusinessException("Hóa đơn đang chờ xác nhận chuyển khoản. Hãy đối soát trước khi thu tiền mặt.");
        }
        // Nhóm chốt: khoản bắt buộc nộp đủ một lần, số tiền nộp phải bằng số tiền hóa đơn
        if (Double.compare(request.getAmount(), bill.getAmount()) != 0) {
            throw new BusinessException("Số tiền nộp phải bằng số tiền hóa đơn: "
                    + FeeRules.money(Math.round(bill.getAmount())) + " đ");
        }
        LocalDate earliest = earliestPaidDate(bill);
        if (earliest != null && request.getPaidDate().isBefore(earliest)) {
            boolean fromCreation = bill.getCreatedAt() != null && earliest.equals(bill.getCreatedAt().toLocalDate());
            throw new BusinessException("Ngày nộp không được trước ngày " + earliest.format(DATE_LABEL)
                    + (fromCreation ? " (ngày lập hóa đơn)" : " (ngày đầu kỳ thu của hóa đơn)"));
        }

        Payment payment = new Payment();
        payment.setFeeId(bill.getFeeId());
        payment.setBillId(bill.getId());
        payment.setApartmentNumber(bill.getApartmentNumber());
        payment.setPayerName(request.getPayerName().trim());
        payment.setAmount(request.getAmount());
        payment.setPaidDate(request.getPaidDate());
        payment.setCollectedBy(collectedBy);
        payment.setNote(request.getNote() == null || request.getNote().isBlank() ? null : request.getNote().trim());
        payment.setMethod("TRANSFER".equals(request.getMethod()) ? "TRANSFER" : "CASH");
        paymentRepository.save(payment);

        bill.markAsPaid();
        billRepository.save(bill);
        return toResponse(payment, bill, feeNames(List.of(bill.getFeeId())));
    }

    /**
     * Ngày nộp sớm nhất: ngày đầu kỳ thu (yyyy-MM) hoặc ngày lập hóa đơn, lấy ngày sớm hơn.
     * Hóa đơn tạo trước cho kỳ sau (VD kỳ 01/2027 lập ngày 12/12/2026) thì nộp được từ ngày lập;
     * hóa đơn tạo bù cho kỳ trước thì nộp được từ đầu kỳ đó. Khoản một lần thì lấy ngày lập hóa đơn.
     */
    static LocalDate earliestPaidDate(Bill bill) {
        LocalDate periodStart = null;
        if (bill.getBillingPeriod() != null) {
            try {
                periodStart = YearMonth.parse(bill.getBillingPeriod()).atDay(1);
            } catch (DateTimeParseException e) {
                // ONCE: không có tháng của kỳ
            }
        }
        LocalDate created = bill.getCreatedAt() == null ? null : bill.getCreatedAt().toLocalDate();
        if (periodStart == null || created == null) {
            return periodStart != null ? periodStart : created;
        }
        return created.isBefore(periodStart) ? created : periodStart;
    }

    /** Hủy phiếu thu nhập nhầm: xóa khoản nộp và trả hóa đơn về Chưa nộp. */
    @Transactional
    public void cancel(Long paymentId) {
        Payment payment = paymentRepository.findById(paymentId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy khoản nộp có mã " + paymentId));
        if (payment.getBillId() != null) {
            billRepository.findById(payment.getBillId()).ifPresent(bill -> {
                bill.setStatus(BillStatus.UNPAID);
                billRepository.save(bill);
            });
        }
        paymentRepository.delete(payment);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> search(Long feeId, String apartmentNumber, LocalDate fromDate, LocalDate toDate) {
        if (fromDate != null && toDate != null && toDate.isBefore(fromDate)) {
            throw new BusinessException("Ngày kết thúc phải sau hoặc trùng ngày bắt đầu");
        }
        List<Payment> payments = paymentRepository.search(feeId, blankToNull(apartmentNumber), fromDate, toDate);
        Map<Long, String> names = feeNames(payments.stream().map(Payment::getFeeId).toList());
        Map<Long, Bill> bills = billRepository.findAllById(payments.stream()
                        .map(Payment::getBillId).filter(id -> id != null).collect(Collectors.toSet()))
                .stream().collect(Collectors.toMap(Bill::getId, Function.identity()));
        return payments.stream().map(p -> toResponse(p, bills.get(p.getBillId()), names)).toList();
    }

    /** Hóa đơn chưa nộp của một khoản thu / một hộ, để màn hình thu phí chọn. */
    @Transactional(readOnly = true)
    public List<UnpaidBillResponse> unpaidBills(Long feeId, String apartmentNumber) {
        List<Bill> bills = billRepository.findFeeBills(BillStatus.UNPAID, feeId, blankToNull(apartmentNumber));
        Map<Long, String> names = feeNames(bills.stream().map(Bill::getFeeId).toList());
        return bills.stream().map(b -> new UnpaidBillResponse(b.getId(), b.getFeeId(), names.get(b.getFeeId()),
                b.getApartmentNumber(), b.getBillingPeriod(), b.getAmount(), b.getDueDate(), b.getDescription(), b.isTransferPending())).toList();
    }

    private Map<Long, String> feeNames(Collection<Long> feeIds) {
        return feeRepository.findAllById(new HashSet<>(feeIds)).stream()
                .collect(Collectors.toMap(Fee::getId, Fee::getName));
    }

    private static PaymentResponse toResponse(Payment p, Bill bill, Map<Long, String> feeNames) {
        return new PaymentResponse(p.getId(), p.getFeeId(), feeNames.get(p.getFeeId()), p.getBillId(),
                bill == null ? null : bill.getBillingPeriod(), p.getApartmentNumber(), p.getPayerName(),
                p.getAmount(), p.getPaidDate(), p.getCollectedBy(), p.getNote(), p.getCreatedAt());
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
