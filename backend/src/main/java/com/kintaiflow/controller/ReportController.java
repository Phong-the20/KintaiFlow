package com.kintaiflow.controller;

import com.kintaiflow.security.UserPrincipal;
import com.kintaiflow.service.ReportExportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
public class ReportController {

    private final ReportExportService reportExportService;

    @GetMapping("/monthly-excel")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ResponseEntity<byte[]> exportMonthlyExcel(@RequestParam(required = false) String yearMonth) {
        String ym = (yearMonth == null || yearMonth.isBlank()) ? YearMonth.now().toString() : yearMonth;
        byte[] bytes = reportExportService.exportMonthlyExcel(ym);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=kintaiflow-" + ym + ".xlsx")
                .contentType(MediaType.parseMediaType(
                        "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"))
                .body(bytes);
    }

    @GetMapping("/personal-pdf")
    public ResponseEntity<byte[]> exportPersonalPdf(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) String yearMonth) {
        String ym = (yearMonth == null || yearMonth.isBlank()) ? YearMonth.now().toString() : yearMonth;
        byte[] bytes = reportExportService.exportPersonalPdf(principal.getId(), ym);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=kintai-" + ym + ".pdf")
                .contentType(MediaType.APPLICATION_PDF)
                .body(bytes);
    }
}
