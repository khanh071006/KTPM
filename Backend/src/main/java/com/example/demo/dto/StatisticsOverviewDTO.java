package com.example.demo.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StatisticsOverviewDTO {
    private Double totalCollected;
    private Double totalUnpaid;
    private List<FeeStatisticsDTO> byFee;
    private List<MonthlyStatisticsDTO> byMonth;
}