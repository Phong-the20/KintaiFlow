package com.kintaiflow.service;

import com.kintaiflow.entity.AttendanceRecord;
import com.kintaiflow.entity.WorkShift;
import com.kintaiflow.entity.enums.AttendanceStatus;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * Pure calculation engine for Japanese enterprise attendance rules:
 * - Break time deduction (e.g. 12:00 - 13:00)
 * - Late arrival beyond grace period
 * - Early leave before shift end
 * - Regular Overtime (after shift end until 22:00)
 * - Night Overtime (22:00 - 05:00)
 * - Holiday / Weekend work classification
 */
@Service
public class AttendanceCalculationService {

    private static final LocalTime NIGHT_OT_START = LocalTime.of(22, 0);
    private static final LocalTime NIGHT_OT_END = LocalTime.of(5, 0);

    public void calculateAndApply(
            AttendanceRecord record,
            WorkShift shift,
            boolean isHolidayOrWeekend) {

        LocalDateTime checkIn = record.getCheckInTime();
        LocalDateTime checkOut = record.getCheckOutTime();
        if (checkIn == null) {
            return;
        }

        LocalDate workDate = record.getWorkDate();
        LocalDateTime shiftStart = LocalDateTime.of(workDate, shift.getStartTime());
        LocalDateTime shiftEnd = LocalDateTime.of(workDate, shift.getEndTime());
        LocalDateTime breakStart = LocalDateTime.of(workDate, shift.getBreakStart());
        LocalDateTime breakEnd = LocalDateTime.of(workDate, shift.getBreakEnd());

        if (isHolidayOrWeekend) {
            record.setLateMinutes(0);
            record.setEarlyLeaveMinutes(0);
            if (checkOut != null && checkOut.isAfter(checkIn)) {
                int worked = computeNetWorkedMinutes(checkIn, checkOut, breakStart, breakEnd);
                int nightMins = computeNightMinutes(checkIn, checkOut, workDate);
                record.setWorkedMinutes(worked);
                record.setHolidayOvertimeMinutes(worked);
                record.setNightOvertimeMinutes(nightMins);
                record.setOvertimeMinutes(0);
            }
            record.setStatus(AttendanceStatus.HOLIDAY_WORK);
            return;
        }

        // Weekday calculation
        int lateMinutes = 0;
        LocalDateTime graceLimit = shiftStart.plusMinutes(shift.getGraceMinutes());
        if (checkIn.isAfter(graceLimit)) {
            lateMinutes = (int) Duration.between(shiftStart, checkIn).toMinutes();
        }
        record.setLateMinutes(lateMinutes);

        if (checkOut == null || !checkOut.isAfter(checkIn)) {
            record.setEarlyLeaveMinutes(0);
            record.setWorkedMinutes(0);
            record.setOvertimeMinutes(0);
            record.setNightOvertimeMinutes(0);
            record.setHolidayOvertimeMinutes(0);
            record.setStatus(lateMinutes > 0 ? AttendanceStatus.LATE : AttendanceStatus.PRESENT);
            return;
        }

        int earlyLeaveMinutes = 0;
        if (checkOut.isBefore(shiftEnd)) {
            earlyLeaveMinutes = (int) Duration.between(checkOut, shiftEnd).toMinutes();
        }
        record.setEarlyLeaveMinutes(earlyLeaveMinutes);

        int worked = computeNetWorkedMinutes(checkIn, checkOut, breakStart, breakEnd);
        record.setWorkedMinutes(worked);

        // Overtime: time worked after shiftEnd
        int totalOt = 0;
        int nightOt = 0;
        if (checkOut.isAfter(shiftEnd)) {
            LocalDateTime otStart = checkIn.isAfter(shiftEnd) ? checkIn : shiftEnd;
            totalOt = (int) Duration.between(otStart, checkOut).toMinutes();
            nightOt = computeNightMinutes(otStart, checkOut, workDate);
        }

        record.setNightOvertimeMinutes(nightOt);
        record.setOvertimeMinutes(Math.max(0, totalOt - nightOt));
        record.setHolidayOvertimeMinutes(0);

        if (lateMinutes > 0 && earlyLeaveMinutes > 0) {
            record.setStatus(AttendanceStatus.LATE_AND_EARLY_LEAVE);
        } else if (lateMinutes > 0) {
            record.setStatus(AttendanceStatus.LATE);
        } else if (earlyLeaveMinutes > 0) {
            record.setStatus(AttendanceStatus.EARLY_LEAVE);
        } else {
            record.setStatus(AttendanceStatus.PRESENT);
        }
    }

    public boolean isWeekend(LocalDate date) {
        DayOfWeek dow = date.getDayOfWeek();
        return dow == DayOfWeek.SATURDAY || dow == DayOfWeek.SUNDAY;
    }

    private int computeNetWorkedMinutes(
            LocalDateTime start,
            LocalDateTime end,
            LocalDateTime breakStart,
            LocalDateTime breakEnd) {
        long total = Duration.between(start, end).toMinutes();
        long breakOverlap = overlapMinutes(start, end, breakStart, breakEnd);
        return (int) Math.max(0, total - breakOverlap);
    }

    private int computeNightMinutes(LocalDateTime start, LocalDateTime end, LocalDate workDate) {
        LocalDateTime nightStart = LocalDateTime.of(workDate, NIGHT_OT_START);
        LocalDateTime nightEnd = LocalDateTime.of(workDate.plusDays(1), NIGHT_OT_END);
        return (int) overlapMinutes(start, end, nightStart, nightEnd);
    }

    private long overlapMinutes(
            LocalDateTime aStart,
            LocalDateTime aEnd,
            LocalDateTime bStart,
            LocalDateTime bEnd) {
        LocalDateTime maxStart = aStart.isAfter(bStart) ? aStart : bStart;
        LocalDateTime minEnd = aEnd.isBefore(bEnd) ? aEnd : bEnd;
        if (minEnd.isAfter(maxStart)) {
            return Duration.between(maxStart, minEnd).toMinutes();
        }
        return 0;
    }
}
