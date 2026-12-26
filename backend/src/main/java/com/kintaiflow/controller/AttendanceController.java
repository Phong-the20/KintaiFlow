package com.kintaiflow.controller;

import com.kintaiflow.common.ApiResponse;
import com.kintaiflow.dto.AttendanceDtos.*;
import com.kintaiflow.security.UserPrincipal;
import com.kintaiflow.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @PostMapping("/check-in")
    public ApiResponse<AttendanceRecordDto> checkIn(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) CheckActionRequest request) {
        return ApiResponse.ok("Checked in successfully", attendanceService.checkIn(principal.getId(), request));
    }

    @PostMapping("/check-out")
    public ApiResponse<AttendanceRecordDto> checkOut(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) CheckActionRequest request) {
        return ApiResponse.ok("Checked out successfully", attendanceService.checkOut(principal.getId(), request));
    }

    @GetMapping("/today")
    public ApiResponse<AttendanceRecordDto> today(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(attendanceService.getToday(principal.getId()));
    }

    @GetMapping("/monthly")
    public ApiResponse<MonthlySummaryDto> monthly(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String yearMonth) {
        String ym = (yearMonth == null || yearMonth.isBlank()) ? YearMonth.now().toString() : yearMonth;
        return ApiResponse.ok(attendanceService.getMonthlySummary(principal.getId(), ym));
    }
}
