package com.example.demo.service;

import com.example.demo.dto.BillDTO;
import com.example.demo.entity.Bill;
import com.example.demo.enums.BillStatus;
import com.example.demo.enums.BillType;
import com.example.demo.exception.BusinessException;
import com.example.demo.repository.ApartmentRepository;
import com.example.demo.repository.BillRepository;
import com.example.demo.repository.ResidentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

/** Issue #10: màn hóa đơn cũ không được làm hóa đơn "Đã nộp" lệch với phiếu thu. */
@ExtendWith(MockitoExtension.class)
class LegacyBillGuardTest {

    @Mock private BillRepository billRepository;
    @Mock private ApartmentRepository apartmentRepository;
    @Mock private NotificationService notificationService;
    @Mock private ResidentRepository residentRepository;
    @Mock private ApartmentFeeUnitService apartmentFeeUnitService;

    @InjectMocks
    private BillService service;

    private Bill feeBill;
    private Bill manualBill;

    @BeforeEach
    void setUp() {
        feeBill = bill(10L, 52L);
        manualBill = bill(11L, null);
    }

    private static Bill bill(Long id, Long feeId) {
        Bill bill = new Bill();
        bill.setId(id);
        bill.setFeeId(feeId);
        bill.setApartmentNumber("A0001");
        bill.setBillType(BillType.SERVICE_COST);
        bill.setAmount(250_000.0);
        bill.setStatus(BillStatus.UNPAID);
        return bill;
    }

    private static BillDTO changes(String apartment, BillType type) {
        return changes(apartment, type, 250_000.0);
    }

    private static BillDTO changes(String apartment, BillType type, Double amount) {
        BillDTO dto = new BillDTO();
        dto.setApartmentNumber(apartment);
        dto.setBillType(type);
        dto.setAmount(amount);
        return dto;
    }

    @Test
    void confirmPaymentRejectsFeeBill() {
        when(billRepository.findById(10L)).thenReturn(Optional.of(feeBill));

        assertThatThrownBy(() -> service.confirmPayment(10L, "admin", true))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn này thuộc khoản thu, hãy ghi nhận nộp tiền ở màn hình Thu phí để có phiếu thu");
        assertThat(feeBill.getStatus()).isEqualTo(BillStatus.UNPAID);
        verify(billRepository, never()).save(any());
    }

    @Test
    void confirmPaymentStillWorksForManualBill() {
        when(billRepository.findById(11L)).thenReturn(Optional.of(manualBill));

        service.confirmPayment(11L, "admin", true);

        assertThat(manualBill.getStatus()).isEqualTo(BillStatus.PAID);
        verify(billRepository).save(manualBill);
    }

    @Test
    void cannotEditPaidBill() {
        feeBill.setStatus(BillStatus.PAID);

        assertThatThrownBy(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST)))
                .isInstanceOf(BusinessException.class)
                .hasMessageStartingWith("Hóa đơn đã nộp, không thể sửa");
    }

    @Test
    void cannotMoveFeeBillToAnotherApartmentOrType() {
        assertThatThrownBy(() -> service.checkEditable(feeBill, changes("A0002", BillType.SERVICE_COST)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn tạo từ khoản thu không được đổi căn hộ hoặc loại hóa đơn");
        assertThatThrownBy(() -> service.checkEditable(feeBill, changes("A0001", BillType.OTHER)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void canEditOtherFieldsOfUnpaidFeeBillWhenAmountUnchanged() {
        assertThatCode(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST)))
                .doesNotThrowAnyException();
        // Ô số tiền trên form có thể gửi lên số thực, vẫn coi là không đổi
        assertThatCode(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST, 250_000.000001)))
                .doesNotThrowAnyException();
    }

    @Test
    void cannotChangeAmountOfFeeBill() {
        feeBill.setAmount(330_000.0);

        assertThatThrownBy(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST, 1.0)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn tạo từ khoản thu không được sửa số tiền (đang là 330.000 đ). "
                        + "Số tiền được tính theo đơn giá của khoản thu");
        assertThatThrownBy(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST, 330_001.0)))
                .isInstanceOf(BusinessException.class);
    }

    @Test
    void canChangeAmountOfManualBill() {
        assertThatCode(() -> service.checkEditable(manualBill, changes("A0002", BillType.OTHER, 1.0)))
                .doesNotThrowAnyException();
    }

    @Test
    void cannotDeleteFeeBillPaidOrNot() {
        when(billRepository.findById(10L)).thenReturn(Optional.of(feeBill));

        assertThatThrownBy(() -> service.deleteBill(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn tạo từ khoản thu không xóa được ở màn Hóa đơn, "
                        + "để danh sách hộ chưa nộp và thống kê không bị lệch");

        feeBill.setStatus(BillStatus.PAID);
        assertThatThrownBy(() -> service.deleteBill(10L))
                .hasMessageStartingWith("Hóa đơn tạo từ khoản thu không xóa được");
        verify(billRepository, never()).deleteById(anyLong());
    }

    @Test
    void cannotDeletePaidManualBill() {
        manualBill.setStatus(BillStatus.PAID);
        when(billRepository.findById(11L)).thenReturn(Optional.of(manualBill));

        assertThatThrownBy(() -> service.deleteBill(11L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Hóa đơn đã nộp, không thể xóa");
        verify(billRepository, never()).deleteById(anyLong());
    }

    @Test
    void canDeleteUnpaidManualBill() {
        when(billRepository.findById(11L)).thenReturn(Optional.of(manualBill));

        service.deleteBill(11L);

        verify(billRepository).deleteById(11L);
    }
}
