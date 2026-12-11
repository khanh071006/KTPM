package com.example.demo.dto.payment;

import java.time.LocalDate;
import java.util.List;

/**
 * Lịch sử nộp tiền của một hộ (căn hộ): mọi hóa đơn kèm trạng thái, và các lần đóng góp tự nguyện.
 *
 * @param unpaidAmount tổng tiền các hóa đơn chưa nộp (còn nợ)
 * @param paidAmount   tổng tiền các hóa đơn đã nộp
 */
public record ApartmentPaymentHistoryResponse(
        String apartmentNumber,
        int unpaidCount,
        int overdueCount,
        long unpaidAmount,
        long paidAmount,
        long contributionAmount,
        List<BillItem> bills,
        List<ContributionItem> contributions) {

    /**
     * Một hóa đơn của hộ.
     *
     * @param status   PAID (đã nộp) / UNPAID (chưa nộp, còn hạn) / OVERDUE (chưa nộp, quá hạn)
     * @param feeName  tên khoản thu; hóa đơn tạo tay kiểu cũ không có khoản thu thì lấy nội dung hóa đơn
     * @param paidDate ngày nộp theo phiếu thu; null nếu chưa nộp hoặc hóa đơn cũ được xác nhận không qua phiếu thu
     */
    public record BillItem(
            Long billId,
            Long feeId,
            String feeName,
            String billingPeriod,
            String description,
            Double amount,
            LocalDate dueDate,
            String status,
            String statusLabel,
            Long paymentId,
            LocalDate paidDate,
            String payerName) {
    }

    /** Một lần đóng góp tự nguyện. */
    public record ContributionItem(
            Long paymentId,
            Long feeId,
            String feeName,
            Double amount,
            LocalDate paidDate,
            String payerName,
            String note) {
    }
}
