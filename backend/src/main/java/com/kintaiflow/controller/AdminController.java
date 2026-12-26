package com.kintaiflow.controller;

import com.kintaiflow.common.ApiResponse;
import com.kintaiflow.dto.AdminDtos.*;
import com.kintaiflow.dto.AuthDtos.UserProfileDto;
import com.kintaiflow.security.UserPrincipal;
import com.kintaiflow.service.AdminService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;

    @GetMapping("/departments")
    public ApiResponse<List<DepartmentDto>> getDepartments() {
        return ApiResponse.ok(adminService.getDepartments());
    }

    @PostMapping("/departments")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<DepartmentDto> createDepartment(@Valid @RequestBody CreateDepartmentDto dto) {
        return ApiResponse.ok("Department created", adminService.createDepartment(dto));
    }

    @GetMapping("/employees")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ApiResponse<List<UserProfileDto>> getEmployees() {
        return ApiResponse.ok(adminService.getAllEmployees());
    }

    @PostMapping("/employees")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<UserProfileDto> createEmployee(@Valid @RequestBody CreateEmployeeDto dto) {
        return ApiResponse.ok("Employee created", adminService.createEmployee(dto));
    }

    @PutMapping("/employees/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<UserProfileDto> updateEmployee(
            @PathVariable Long id,
            @Valid @RequestBody UpdateEmployeeDto dto) {
        return ApiResponse.ok("Employee updated", adminService.updateEmployee(id, dto));
    }

    @GetMapping("/holidays")
    public ApiResponse<List<HolidayDto>> getHolidays() {
        return ApiResponse.ok(adminService.getHolidays());
    }

    @PostMapping("/holidays")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<HolidayDto> createHoliday(@Valid @RequestBody CreateHolidayDto dto) {
        return ApiResponse.ok("Holiday added", adminService.createHoliday(dto));
    }

    @DeleteMapping("/holidays/{id}")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<Void> deleteHoliday(@PathVariable Long id) {
        adminService.deleteHoliday(id);
        return ApiResponse.ok("Holiday deleted", null);
    }

    @GetMapping("/closings")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ApiResponse<List<MonthlyClosingDto>> getClosings() {
        return ApiResponse.ok(adminService.getMonthlyClosings());
    }

    @PostMapping("/closings")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<MonthlyClosingDto> closeMonth(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CloseMonthDto dto) {
        return ApiResponse.ok("Month closed", adminService.closeMonth(principal.getId(), dto));
    }

    @GetMapping("/shifts")
    public ApiResponse<List<WorkShiftDto>> getShifts() {
        return ApiResponse.ok(adminService.getWorkShifts());
    }
}
