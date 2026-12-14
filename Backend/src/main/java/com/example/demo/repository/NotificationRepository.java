package com.example.demo.repository;

import com.example.demo.entity.Notification;
import com.example.demo.entity.Resident;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    List<Notification> findByResidentOrderByCreatedAtDesc(Resident resident);
    int countByResidentAndReadFalse(Resident resident);

    @Modifying
    @Query("UPDATE Notification n SET n.read = true WHERE n.resident = :resident AND n.read = false")
    void markAllAsRead(@Param("resident") Resident resident);

    List<Notification> findByResidentAndReadFalse(Resident resident);

    /** Xóa mọi thông báo của một cư dân (trước khi xóa cư dân, tránh lỗi khóa ngoại). */
    @Modifying
    @Query("DELETE FROM Notification n WHERE n.resident.id = :residentId")
    int deleteByResidentId(@Param("residentId") Long residentId);

}