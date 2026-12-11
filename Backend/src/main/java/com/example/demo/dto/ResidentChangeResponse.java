package com.example.demo.dto;

import com.example.demo.enums.ResidentChangeType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ResidentChangeResponse {
    private Long id;
    private Long residentId;
    private String residentName;
    private String apartmentNumber;
    private ResidentChangeType changeType;
    private LocalDate startDate;
    private LocalDate endDate;
    private String reason;
    private String createdBy;
    private LocalDateTime createdAt;
}