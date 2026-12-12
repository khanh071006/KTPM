package com.example.demo.repository;

import com.example.demo.entity.ManualNotification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ManualNotificationRepository extends JpaRepository<ManualNotification, Long> {

    /** Các thông báo thủ công có cư dân này trong danh sách người nhận. */
    @Query("SELECT DISTINCT m FROM ManualNotification m JOIN m.residents r WHERE r.id = :residentId")
    List<ManualNotification> findByResidentId(@Param("residentId") Long residentId);

}