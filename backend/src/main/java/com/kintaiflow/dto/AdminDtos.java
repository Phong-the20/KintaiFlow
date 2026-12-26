package com.kintaiflow.dto;

import com.kintaiflow.entity.enums.Role;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;

public final class AdminDtos {
    private AdminDtos() {}

    public record DepartmentDto(
            Long id,
            String code,
            String name,
            String nameJa,
            Long managerId
    ) {}

    public record CreateDepartmentDto(
            @NotBlank @Size(max = 20) String code,
            @NotBlank @Size(max = 100) String name,
            @NotBlank @Size(max = 100) String nameJa,
            Long managerId
    ) {}

    public record CreateEmployeeDto(
            @NotBlank @Size(max = 20) String employeeCode,
            @NotBlank @Email String email,
            @NotBlank @Size(min = 6, max = 100) String password,
            @NotBlank @Size(max = 100) String fullName,
            @Size(max = 100) String fullNameJa,
            @NotNull Role role,
            @NotNull Long departmentId,
            @DecimalMin("0.0") @DecimalMax("30.0") BigDecimal annualLeaveBalance
    ) {}

    public record UpdateEmployeeDto(
            @NotBlank @Size(max = 100) String fullName,
            @Size(max = 100) String fullNameJa,
            @NotNull Role role,
            @NotNull Long departmentId,
            @NotNull @DecimalMin("0.0") @DecimalMax("30.0") BigDecimal annualLeaveBalance,
            boolean active
    ) {}

    public record HolidayDto(
            Long id,
            LocalDate holidayDate,
            String name,
            String nameJa,
            boolean national
    ) {}

    public record CreateHolidayDto(
            @NotNull LocalDate holidayDate,
            @NotBlank @Size(max = 120) String name,
            @NotBlank @Size(max = 120) String nameJa,
            boolean national
    ) {}

    public record MonthlyClosingDto(
            Long id,
            String yearMonth,
            String closedByName,
            Instant closedAt,
            String note
    ) {}

    public record CloseMonthDto(
            @NotBlank @Pattern(regexp = "\\d{4}-\\d{2}", message = "Format must be YYYY-MM") String yearMonth,
            @Size(max = 300) String note
    ) {}

    public record WorkShiftDto(
            Long id,
            String code,
            String name,
            LocalTime startTime,
            LocalTime endTime,
            LocalTime breakStart,
            LocalTime breakEnd,
            int graceMinutes,
            boolean isDefault
    ) {}
}
