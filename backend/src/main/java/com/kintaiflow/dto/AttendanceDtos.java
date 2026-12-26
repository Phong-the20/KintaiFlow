package com.kintaiflow.dto;

import com.kintaiflow.entity.enums.AttendanceStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public final class AttendanceDtos {
    private AttendanceDtos() {}

    public record CheckActionRequest(String note) {}

    public record AttendanceRecordDto(
            Long id,
            Long userId,
            String employeeCode,
            String employeeName,
            LocalDate workDate,
            LocalDateTime checkInTime,
            LocalDateTime checkOutTime,
            int workedMinutes,
            int lateMinutes,
            int earlyLeaveMinutes,
            int overtimeMinutes,
            int nightOvertimeMinutes,
            int holidayOvertimeMinutes,
            AttendanceStatus status,
            String note
    ) {}

    public record MonthlySummaryDto(
            String yearMonth,
            boolean closed,
            int totalWorkDays,
            int totalWorkedMinutes,
            int totalOvertimeMinutes,
            int totalNightOvertimeMinutes,
            int totalHolidayOvertimeMinutes,
            int totalLateMinutes,
            int lateCount,
            List<AttendanceRecordDto> records
    ) {}
}
