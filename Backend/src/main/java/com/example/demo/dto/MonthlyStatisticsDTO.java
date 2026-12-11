package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MonthlyStatisticsDTO {
    private String month;
    private Double totalCollected;
    private Double totalUnpaid;
}