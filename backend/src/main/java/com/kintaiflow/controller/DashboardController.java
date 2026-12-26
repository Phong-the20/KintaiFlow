package com.kintaiflow.controller;

import com.kintaiflow.common.ApiResponse;
import com.kintaiflow.dto.DashboardDtos.DashboardOverviewDto;
import com.kintaiflow.security.UserPrincipal;
import com.kintaiflow.service.DashboardService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/dashboard")
@RequiredArgsConstructor
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewDto> overview(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String yearMonth) {
        String ym = (yearMonth == null || yearMonth.isBlank()) ? YearMonth.now().toString() : yearMonth;
        return ApiResponse.ok(dashboardService.getOverview(principal.getId(), ym));
    }
}
