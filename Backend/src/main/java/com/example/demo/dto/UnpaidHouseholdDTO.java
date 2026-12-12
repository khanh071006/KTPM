package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class UnpaidHouseholdDTO {
    private Long billId;
    private Long feeId;
    private String feeName;
    private String billingPeriod;
    private String apartmentNumber;
    private String headName;
    private Double debtAmount;
    private LocalDate dueDate;
    private List<Long> residentIds;
}