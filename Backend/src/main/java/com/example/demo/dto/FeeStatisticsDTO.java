package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class FeeStatisticsDTO {
    private Long feeId;
    private String feeName;
    private String feeType;
    private Double totalCollected;
    private Double totalUnpaid;
    private Long paidCount;
    private Long unpaidCount;
}