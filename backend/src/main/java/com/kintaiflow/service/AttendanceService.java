package com.kintaiflow.service;

import com.kintaiflow.common.BusinessException;
import com.kintaiflow.dto.AttendanceDtos.*;
import com.kintaiflow.entity.AttendanceRecord;
import com.kintaiflow.entity.User;
import com.kintaiflow.entity.WorkShift;
import com.kintaiflow.repository.AttendanceRecordRepository;
import com.kintaiflow.repository.HolidayRepository;
import com.kintaiflow.repository.MonthlyClosingRepository;
import com.kintaiflow.repository.UserRepository;
import com.kintaiflow.repository.WorkShiftRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AttendanceRecordRepository attendanceRepository;
    private final UserRepository userRepository;
    private final WorkShiftRepository workShiftRepository;
    private final HolidayRepository holidayRepository;
    private final MonthlyClosingRepository monthlyClosingRepository;
    private final AttendanceCalculationService calculationService;

    @Transactional
    public AttendanceRecordDto checkIn(Long userId, CheckActionRequest request) {
        LocalDate today = LocalDate.now();
        ensureMonthNotClosed(YearMonth.from(today));

        User user = findUser(userId);
        attendanceRepository.findByUserIdAndWorkDate(userId, today).ifPresent(existing -> {
            if (existing.getCheckInTime() != null) {
                throw new BusinessException("ALREADY_CHECKED_IN", "You have already checked in today");
            }
            if (existing.getStatus() == com.kintaiflow.entity.enums.AttendanceStatus.ON_LEAVE) {
                throw new BusinessException("ON_APPROVED_LEAVE", "You are on approved leave today");
            }
        });

        WorkShift shift = resolveShift(user);
        boolean isHolidayOrWeekend = isHolidayOrWeekend(today);

        AttendanceRecord record = attendanceRepository.findByUserIdAndWorkDate(userId, today)
                .orElseGet(() -> AttendanceRecord.builder()
                        .user(user)
                        .workDate(today)
                        .build());

        record.setCheckInTime(LocalDateTime.now().withSecond(0).withNano(0));
        if (request != null && request.note() != null && !request.note().isBlank()) {
            record.setNote(request.note().trim());
        }

        calculationService.calculateAndApply(record, shift, isHolidayOrWeekend);
        return toDto(attendanceRepository.save(record));
    }

    @Transactional
    public AttendanceRecordDto checkOut(Long userId, CheckActionRequest request) {
        LocalDate today = LocalDate.now();
        ensureMonthNotClosed(YearMonth.from(today));

        User user = findUser(userId);
        AttendanceRecord record = attendanceRepository.findByUserIdAndWorkDate(userId, today)
                .orElseThrow(() -> new BusinessException("NOT_CHECKED_IN", "You must check in before checking out"));

        if (record.getCheckInTime() == null) {
            throw new BusinessException("NOT_CHECKED_IN", "You must check in before checking out");
        }
        if (record.getCheckOutTime() != null) {
            throw new BusinessException("ALREADY_CHECKED_OUT", "You have already checked out today");
        }

        record.setCheckOutTime(LocalDateTime.now().withSecond(0).withNano(0));
        if (request != null && request.note() != null && !request.note().isBlank()) {
            String prev = record.getNote() == null ? "" : record.getNote() + " | ";
            record.setNote(prev + request.note().trim());
        }

        WorkShift shift = resolveShift(user);
        calculationService.calculateAndApply(record, shift, isHolidayOrWeekend(today));
        return toDto(attendanceRepository.save(record));
    }

    @Transactional(readOnly = true)
    public AttendanceRecordDto getToday(Long userId) {
        return attendanceRepository.findByUserIdAndWorkDate(userId, LocalDate.now())
                .map(AttendanceService::toDto)
                .orElse(null);
    }

    @Transactional(readOnly = true)
    public MonthlySummaryDto getMonthlySummary(Long userId, String yearMonthStr) {
        YearMonth ym = YearMonth.parse(yearMonthStr);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        List<AttendanceRecord> records = attendanceRepository
                .findByUserIdAndWorkDateBetweenOrderByWorkDateAsc(userId, start, end);

        int totalWorkDays = (int) records.stream().filter(r -> r.getCheckInTime() != null).count();
        int totalWorked = records.stream().mapToInt(AttendanceRecord::getWorkedMinutes).sum();
        int totalOt = records.stream().mapToInt(AttendanceRecord::getOvertimeMinutes).sum();
        int totalNightOt = records.stream().mapToInt(AttendanceRecord::getNightOvertimeMinutes).sum();
        int totalHolidayOt = records.stream().mapToInt(AttendanceRecord::getHolidayOvertimeMinutes).sum();
        int totalLate = records.stream().mapToInt(AttendanceRecord::getLateMinutes).sum();
        int lateCount = (int) records.stream().filter(r -> r.getLateMinutes() > 0).count();
        boolean closed = monthlyClosingRepository.existsByYearMonth(yearMonthStr);

        return new MonthlySummaryDto(
                yearMonthStr,
                closed,
                totalWorkDays,
                totalWorked,
                totalOt,
                totalNightOt,
                totalHolidayOt,
                totalLate,
                lateCount,
                records.stream().map(AttendanceService::toDto).toList()
        );
    }

    public boolean isHolidayOrWeekend(LocalDate date) {
        return calculationService.isWeekend(date) || holidayRepository.existsByHolidayDate(date);
    }

    public void ensureMonthNotClosed(YearMonth ym) {
        if (monthlyClosingRepository.existsByYearMonth(ym.toString())) {
            throw new BusinessException("MONTH_CLOSED",
                    "Attendance for " + ym + " is already closed by HR", HttpStatus.CONFLICT);
        }
    }

    public WorkShift resolveShift(User user) {
        if (user.getShift() != null) {
            return user.getShift();
        }
        return workShiftRepository.findByIsDefaultTrue()
                .orElseThrow(() -> new BusinessException("SHIFT_NOT_FOUND", "Default work shift not configured"));
    }

    private User findUser(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));
    }

    public static AttendanceRecordDto toDto(AttendanceRecord r) {
        return new AttendanceRecordDto(
                r.getId(),
                r.getUser().getId(),
                r.getUser().getEmployeeCode(),
                r.getUser().getFullName(),
                r.getWorkDate(),
                r.getCheckInTime(),
                r.getCheckOutTime(),
                r.getWorkedMinutes(),
                r.getLateMinutes(),
                r.getEarlyLeaveMinutes(),
                r.getOvertimeMinutes(),
                r.getNightOvertimeMinutes(),
                r.getHolidayOvertimeMinutes(),
                r.getStatus(),
                r.getNote()
        );
    }
}
