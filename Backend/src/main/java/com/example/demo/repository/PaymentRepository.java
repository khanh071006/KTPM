package com.example.demo.repository;

import com.example.demo.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, Long> {

    Optional<Payment> findByBillId(Long billId);

    boolean existsByFeeId(Long feeId);

    @Query("""
            SELECT p FROM Payment p
            WHERE (:feeId IS NULL OR p.feeId = :feeId)
              AND (:apartmentNumber IS NULL OR p.apartmentNumber = :apartmentNumber)
              AND (:fromDate IS NULL OR p.paidDate >= :fromDate)
              AND (:toDate IS NULL OR p.paidDate <= :toDate)
            ORDER BY p.paidDate DESC, p.id DESC
            """)
    List<Payment> search(@Param("feeId") Long feeId,
                         @Param("apartmentNumber") String apartmentNumber,
                         @Param("fromDate") LocalDate fromDate,
                         @Param("toDate") LocalDate toDate);
}
