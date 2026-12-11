package com.example.demo.controller;

import com.example.demo.dto.contribution.ContributionCampaignResponse;
import com.example.demo.dto.contribution.ContributionRequest;
import com.example.demo.dto.contribution.ContributionResponse;
import com.example.demo.exception.BlueMoonApi;
import com.example.demo.service.ContributionService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.time.LocalDate;
import java.util.List;

/** Đợt đóng góp tự nguyện và ghi nhận đóng góp của các hộ – chỉ Ban quản trị. */
@RestController
@RequestMapping("/api/admin/contributions")
@RequiredArgsConstructor
@BlueMoonApi
public class ContributionController {

    private final ContributionService contributionService;

    /** Các đợt đóng góp kèm tổng tiền đã góp của từng quỹ. */
    @GetMapping("/campaigns")
    public List<ContributionCampaignResponse> campaigns() {
        return contributionService.campaigns();
    }

    @GetMapping
    public List<ContributionResponse> list(@RequestParam(required = false) Long feeId,
                                           @RequestParam(required = false) String apartmentNumber,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return contributionService.search(feeId, apartmentNumber, fromDate, toDate);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ContributionResponse record(@Valid @RequestBody ContributionRequest request, Principal principal) {
        return contributionService.record(request, principal == null ? "unknown" : principal.getName());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable Long id) {
        contributionService.cancel(id);
    }
}
