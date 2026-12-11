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
        BillDTO dto = new BillDTO();
        dto.setApartmentNumber(apartment);
        dto.setBillType(type);
        dto.setAmount(300_000.0);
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
    void canEditAmountOfUnpaidFeeBill() {
        assertThatCode(() -> service.checkEditable(feeBill, changes("A0001", BillType.SERVICE_COST)))
                .doesNotThrowAnyException();
    }

    @Test
    void cannotDeletePaidBill() {
        feeBill.setStatus(BillStatus.PAID);
        when(billRepository.findById(10L)).thenReturn(Optional.of(feeBill));

        assertThatThrownBy(() -> service.deleteBill(10L))
                .isInstanceOf(BusinessException.class)
                .hasMessageStartingWith("Hóa đơn đã nộp, không thể xóa");
        verify(billRepository, never()).deleteById(anyLong());
    }

    @Test
    void canDeleteUnpaidBill() {
        when(billRepository.findById(10L)).thenReturn(Optional.of(feeBill));

        service.deleteBill(10L);

        verify(billRepository).deleteById(10L);
    }
}
