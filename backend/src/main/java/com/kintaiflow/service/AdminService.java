package com.kintaiflow.service;

import com.kintaiflow.common.BusinessException;
import com.kintaiflow.dto.AdminDtos.*;
import com.kintaiflow.dto.AuthDtos.UserProfileDto;
import com.kintaiflow.entity.*;
import com.kintaiflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminService {

    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final HolidayRepository holidayRepository;
    private final MonthlyClosingRepository monthlyClosingRepository;
    private final WorkShiftRepository workShiftRepository;
    private final PasswordEncoder passwordEncoder;

    @Transactional(readOnly = true)
    public List<DepartmentDto> getDepartments() {
        return departmentRepository.findAll().stream()
                .map(d -> new DepartmentDto(d.getId(), d.getCode(), d.getName(), d.getNameJa(), d.getManagerId()))
                .toList();
    }

    @Transactional
    public DepartmentDto createDepartment(CreateDepartmentDto dto) {
        if (departmentRepository.findByCode(dto.code()).isPresent()) {
            throw new BusinessException("DUPLICATE_CODE", "Department code already exists");
        }
        Department saved = departmentRepository.save(Department.builder()
                .code(dto.code().trim().toUpperCase())
                .name(dto.name().trim())
                .nameJa(dto.nameJa().trim())
                .managerId(dto.managerId())
                .build());
        return new DepartmentDto(saved.getId(), saved.getCode(), saved.getName(), saved.getNameJa(), saved.getManagerId());
    }

    @Transactional(readOnly = true)
    public List<UserProfileDto> getAllEmployees() {
        return userRepository.findAllByOrderByEmployeeCodeAsc().stream()
                .map(AuthService::toProfileDto)
                .toList();
    }

    @Transactional
    public UserProfileDto createEmployee(CreateEmployeeDto dto) {
        if (userRepository.existsByEmail(dto.email())) {
            throw new BusinessException("DUPLICATE_EMAIL", "Email already exists");
        }
        if (userRepository.existsByEmployeeCode(dto.employeeCode())) {
            throw new BusinessException("DUPLICATE_EMPLOYEE_CODE", "Employee code already exists");
        }
        Department dept = departmentRepository.findById(dto.departmentId())
                .orElseThrow(() -> new BusinessException("DEPARTMENT_NOT_FOUND", "Department not found", HttpStatus.NOT_FOUND));
        WorkShift shift = workShiftRepository.findByIsDefaultTrue().orElse(null);

        User user = User.builder()
                .employeeCode(dto.employeeCode().trim().toUpperCase())
                .email(dto.email().trim().toLowerCase())
                .passwordHash(passwordEncoder.encode(dto.password()))
                .fullName(dto.fullName().trim())
                .fullNameJa(dto.fullNameJa())
                .role(dto.role())
                .department(dept)
                .shift(shift)
                .annualLeaveBalance(dto.annualLeaveBalance() != null ? dto.annualLeaveBalance() : BigDecimal.valueOf(12.0))
                .active(true)
                .build();

        return AuthService.toProfileDto(userRepository.save(user));
    }

    @Transactional
    public UserProfileDto updateEmployee(Long id, UpdateEmployeeDto dto) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "Employee not found", HttpStatus.NOT_FOUND));
        Department dept = departmentRepository.findById(dto.departmentId())
                .orElseThrow(() -> new BusinessException("DEPARTMENT_NOT_FOUND", "Department not found", HttpStatus.NOT_FOUND));

        user.setFullName(dto.fullName().trim());
        user.setFullNameJa(dto.fullNameJa());
        user.setRole(dto.role());
        user.setDepartment(dept);
        user.setAnnualLeaveBalance(dto.annualLeaveBalance());
        user.setActive(dto.active());

        return AuthService.toProfileDto(userRepository.save(user));
    }

    @Transactional(readOnly = true)
    public List<HolidayDto> getHolidays() {
        return holidayRepository.findAllByOrderByHolidayDateAsc().stream()
                .map(h -> new HolidayDto(h.getId(), h.getHolidayDate(), h.getName(), h.getNameJa(), h.isNational()))
                .toList();
    }

    @Transactional
    public HolidayDto createHoliday(CreateHolidayDto dto) {
        if (holidayRepository.existsByHolidayDate(dto.holidayDate())) {
            throw new BusinessException("DUPLICATE_HOLIDAY", "Holiday already exists on " + dto.holidayDate());
        }
        Holiday saved = holidayRepository.save(Holiday.builder()
                .holidayDate(dto.holidayDate())
                .name(dto.name().trim())
                .nameJa(dto.nameJa().trim())
                .national(dto.national())
                .build());
        return new HolidayDto(saved.getId(), saved.getHolidayDate(), saved.getName(), saved.getNameJa(), saved.isNational());
    }

    @Transactional
    public void deleteHoliday(Long id) {
        if (!holidayRepository.existsById(id)) {
            throw new BusinessException("HOLIDAY_NOT_FOUND", "Holiday not found", HttpStatus.NOT_FOUND);
        }
        holidayRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public List<MonthlyClosingDto> getMonthlyClosings() {
        return monthlyClosingRepository.findAllByOrderByYearMonthDesc().stream()
                .map(c -> new MonthlyClosingDto(c.getId(), c.getYearMonth(), c.getClosedBy().getFullName(), c.getClosedAt(), c.getNote()))
                .toList();
    }

    @Transactional
    public MonthlyClosingDto closeMonth(Long hrUserId, CloseMonthDto dto) {
        if (monthlyClosingRepository.existsByYearMonth(dto.yearMonth())) {
            throw new BusinessException("ALREADY_CLOSED", "Month " + dto.yearMonth() + " is already closed");
        }
        User hr = userRepository.findById(hrUserId)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));

        MonthlyClosing saved = monthlyClosingRepository.save(MonthlyClosing.builder()
                .yearMonth(dto.yearMonth())
                .closedBy(hr)
                .note(dto.note())
                .build());
        return new MonthlyClosingDto(saved.getId(), saved.getYearMonth(), hr.getFullName(), saved.getClosedAt(), saved.getNote());
    }

    @Transactional(readOnly = true)
    public List<WorkShiftDto> getWorkShifts() {
        return workShiftRepository.findAll().stream()
                .map(s -> new WorkShiftDto(s.getId(), s.getCode(), s.getName(), s.getStartTime(),
                        s.getEndTime(), s.getBreakStart(), s.getBreakEnd(), s.getGraceMinutes(), s.isDefault()))
                .toList();
    }
}
