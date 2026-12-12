package com.example.demo.repository;

import com.example.demo.entity.ResidentChange;
import com.example.demo.enums.ResidentChangeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResidentChangeRepository extends JpaRepository<ResidentChange, Long> {
    boolean existsByResidentId(Long residentId);

    @Query("""
            SELECT rc FROM ResidentChange rc
            WHERE (:residentId IS NULL OR rc.residentId = :residentId)
              AND (:apartmentNumber IS NULL OR rc.apartmentNumber = :apartmentNumber)
              AND (:changeType IS NULL OR rc.changeType = :changeType)
            ORDER BY rc.startDate DESC, rc.id DESC
            """)
    List<ResidentChange> search(@Param("residentId") Long residentId,
                                @Param("apartmentNumber") String apartmentNumber,
                                @Param("changeType") ResidentChangeType changeType);
}