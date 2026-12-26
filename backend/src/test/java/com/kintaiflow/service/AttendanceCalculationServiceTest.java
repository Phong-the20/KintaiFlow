package com.kintaiflow.service;

import com.kintaiflow.entity.AttendanceRecord;
import com.kintaiflow.entity.WorkShift;
import com.kintaiflow.entity.enums.AttendanceStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;

class AttendanceCalculationServiceTest {

    private AttendanceCalculationService service;
    private WorkShift standardShift;
    private final LocalDate workDate = LocalDate.of(2026, 12, 21); // Monday

    @BeforeEach
    void setUp() {
        service = new AttendanceCalculationService();
        standardShift = WorkShift.builder()
                .code("STD_JP")
                .name("Standard Japan Shift")
                .startTime(LocalTime.of(9, 0))
                .endTime(LocalTime.of(18, 0))
                .breakStart(LocalTime.of(12, 0))
                .breakEnd(LocalTime.of(13, 0))
                .graceMinutes(5)
                .isDefault(true)
                .build();
    }

    @Test
    @DisplayName("Standard 09:00-18:00 subtracts 60m lunch break and yields 480m worked")
    void standardDayCalculation() {
        AttendanceRecord record = AttendanceRecord.builder()
                .workDate(workDate)
                .checkInTime(LocalDateTime.of(workDate, LocalTime.of(9, 0)))
                .checkOutTime(LocalDateTime.of(workDate, LocalTime.of(18, 0)))
                .build();

        service.calculateAndApply(record, standardShift, false);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(record.getWorkedMinutes()).isEqualTo(480);
        assertThat(record.getLateMinutes()).isZero();
        assertThat(record.getEarlyLeaveMinutes()).isZero();
        assertThat(record.getOvertimeMinutes()).isZero();
    }

    @Test
    @DisplayName("Arrival within 5-minute grace period is not marked late")
    void gracePeriodArrivalIsPresent() {
        AttendanceRecord record = AttendanceRecord.builder()
                .workDate(workDate)
                .checkInTime(LocalDateTime.of(workDate, LocalTime.of(9, 5)))
                .checkOutTime(LocalDateTime.of(workDate, LocalTime.of(18, 0)))
                .build();

        service.calculateAndApply(record, standardShift, false);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(record.getLateMinutes()).isZero();
    }

    @Test
    @DisplayName("Arrival at 09:20 marks LATE with 20 late minutes")
    void lateArrivalCalculation() {
        AttendanceRecord record = AttendanceRecord.builder()
                .workDate(workDate)
                .checkInTime(LocalDateTime.of(workDate, LocalTime.of(9, 20)))
                .checkOutTime(LocalDateTime.of(workDate, LocalTime.of(18, 0)))
                .build();

        service.calculateAndApply(record, standardShift, false);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.LATE);
        assertThat(record.getLateMinutes()).isEqualTo(20);
        assertThat(record.getWorkedMinutes()).isEqualTo(460);
    }

    @Test
    @DisplayName("Working 09:00-23:00 splits regular OT (240m) and night OT (60m)")
    void regularAndNightOvertimeSplit() {
        AttendanceRecord record = AttendanceRecord.builder()
                .workDate(workDate)
                .checkInTime(LocalDateTime.of(workDate, LocalTime.of(9, 0)))
                .checkOutTime(LocalDateTime.of(workDate, LocalTime.of(23, 0)))
                .build();

        service.calculateAndApply(record, standardShift, false);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.PRESENT);
        assertThat(record.getWorkedMinutes()).isEqualTo(780);
        assertThat(record.getOvertimeMinutes()).isEqualTo(240);
        assertThat(record.getNightOvertimeMinutes()).isEqualTo(60);
        assertThat(record.getHolidayOvertimeMinutes()).isZero();
    }

    @Test
    @DisplayName("Weekend or national holiday work counts all net hours as holiday overtime")
    void holidayWorkCalculation() {
        LocalDate saturday = LocalDate.of(2026, 12, 26);
        AttendanceRecord record = AttendanceRecord.builder()
                .workDate(saturday)
                .checkInTime(LocalDateTime.of(saturday, LocalTime.of(10, 0)))
                .checkOutTime(LocalDateTime.of(saturday, LocalTime.of(15, 0)))
                .build();

        service.calculateAndApply(record, standardShift, true);

        assertThat(record.getStatus()).isEqualTo(AttendanceStatus.HOLIDAY_WORK);
        assertThat(record.getWorkedMinutes()).isEqualTo(240); // 5h - 1h break
        assertThat(record.getHolidayOvertimeMinutes()).isEqualTo(240);
        assertThat(record.getLateMinutes()).isZero();
    }
}
