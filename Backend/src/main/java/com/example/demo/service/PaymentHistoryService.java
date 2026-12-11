package com.example.demo.service;

import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse;
import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse.BillItem;
import com.example.demo.dto.payment.ApartmentPaymentHistoryResponse.ContributionItem;
import com.example.demo.entity.Bill;
import com.example.demo.entity.Fee;
import com.example.demo.entity.Payment;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.FeeRepository;
import com.example.demo.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** US11 / issue #16: lịch sử các khoản đã nộp và còn nợ của một hộ. */
@Service
@RequiredArgsConstructor
public class PaymentHistoryService {

    private final ApartmentRepository apartmentRepository;
    private final BillRepository billRepository;
    private final PaymentRepository paymentRepository;
    private final FeeRepository feeRepository;

    /** Đồng hồ để xác định hóa đơn quá hạn; test thay bằng Clock.fixed. */
    Clock clock = Clock.systemDefaultZone();

    @Transactional(readOnly = true)
    public ApartmentPaymentHistoryResponse history(String apartmentNumber) {
        String number = apartmentNumber == null ? "" : apartmentNumber.trim();
        if (apartmentRepository.findByApartmentNumber(number) == null) {
            throw new ResourceNotFoundException("Không tìm thấy căn hộ " + number);
        }

        List<Bill> bills = billRepository.findByApartmentNumberOrderByDueDateDescIdDesc(number);
        List<Payment> payments = paymentRepository.search(null, number, null, null);
        Map<Long, Payment> paymentByBill = payments.stream().filter(p -> p.getBillId() != null)
                .collect(Collectors.toMap(Payment::getBillId, Function.identity(), (a, b) -> a));
        List<Payment> contributions = payments.stream().filter(p -> p.getBillId() == null).toList();

        Set<Long> feeIds = Stream.concat(bills.stream().map(Bill::getFeeId), payments.stream().map(Payment::getFeeId))
                .filter(Objects::nonNull).collect(Collectors.toCollection(HashSet::new));
        Map<Long, String> feeNames = feeRepository.findAllById(feeIds).stream()
                .collect(Collectors.toMap(Fee::getId, Fee::getName));

        LocalDate today = LocalDate.now(clock);
        List<BillItem> billItems = bills.stream()
                .map(b -> toItem(b, paymentByBill.get(b.getId()), feeNames, today)).toList();
        List<ContributionItem> contributionItems = contributions.stream()
                .map(p -> new ContributionItem(p.getId(), p.getFeeId(), feeNames.get(p.getFeeId()), p.getAmount(),
                        p.getPaidDate(), p.getPayerName(), p.getNote()))
                .toList();

        List<BillItem> unpaid = billItems.stream().filter(b -> !"PAID".equals(b.status())).toList();
        return new ApartmentPaymentHistoryResponse(number,
                unpaid.size(),
                (int) unpaid.stream().filter(b -> "OVERDUE".equals(b.status())).count(),
                sum(unpaid.stream().map(BillItem::amount)),
                sum(billItems.stream().filter(b -> "PAID".equals(b.status())).map(BillItem::amount)),
                sum(contributionItems.stream().map(ContributionItem::amount)),
                billItems, contributionItems);
    }

    private static BillItem toItem(Bill bill, Payment payment, Map<Long, String> feeNames, LocalDate today) {
        String status;
        String label;
        if (bill.isPaid()) {
            status = "PAID";
            label = "Đã nộp";
        } else if (bill.getDueDate() != null && bill.getDueDate().isBefore(today)) {
            status = "OVERDUE";
            label = "Quá hạn";
        } else {
            status = "UNPAID";
            label = "Chưa nộp";
        }
        String feeName = bill.getFeeId() != null ? feeNames.get(bill.getFeeId()) : bill.getDescription();
        return new BillItem(bill.getId(), bill.getFeeId(), feeName, bill.getBillingPeriod(), bill.getDescription(),
                bill.getAmount(), bill.getDueDate(), status, label,
                payment == null ? null : payment.getId(),
                payment == null ? null : payment.getPaidDate(),
                payment == null ? null : payment.getPayerName());
    }

    private static long sum(Stream<Double> amounts) {
        return Math.round(amounts.filter(Objects::nonNull).mapToDouble(Double::doubleValue).sum());
    }
}
