package com.example.demo.controller;

import com.example.demo.dto.StatisticsOverviewDTO;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.StatisticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

/** Thống kê thu phí. Gắn {@link BlueMoonApi}: kỳ sai hoặc feeId không phải số trả 400 kèm câu tiếng Việt. */
@RestController
@RequestMapping("/api/admin/statistics")
@RequiredArgsConstructor
@BlueMoonApi
public class StatisticsController {

    private final StatisticsService statisticsService;

    @GetMapping("/overview")
    public ResponseEntity<StatisticsOverviewDTO> getOverview(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) Long feeId) {
        return ResponseEntity.ok(statisticsService.getOverview(period, feeId));
    }

    @GetMapping("/export")
    public ResponseEntity<byte[]> exportExcel(
            @RequestParam(required = false) String period,
            @RequestParam(required = false) Long feeId) throws IOException {
        byte[] bytes = statisticsService.exportExcel(period, feeId);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"thong-ke-thu-phi.xlsx\"")
                .contentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }
}