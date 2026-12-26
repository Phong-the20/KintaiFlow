package com.kintaiflow.service;

import com.kintaiflow.dto.DashboardDtos.*;
import com.kintaiflow.entity.AttendanceRecord;
import com.kintaiflow.entity.Department;
import com.kintaiflow.entity.User;
import com.kintaiflow.entity.enums.RequestStatus;
import com.kintaiflow.entity.enums.Role;
import com.kintaiflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final UserRepository userRepository;
    private final DepartmentRepository departmentRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final LeaveOtRequestRepository requestRepository;
    private final MonthlyClosingRepository monthlyClosingRepository;

    @Transactional(readOnly = true)
    public DashboardOverviewDto getOverview(Long userId, String yearMonthStr) {
        YearMonth ym = YearMonth.parse(yearMonthStr);
        LocalDate start = ym.atDay(1);
        LocalDate end = ym.atEndOfMonth();

        User currentUser = userRepository.findById(userId).orElseThrow();
        List<User> allUsers = userRepository.findAllByOrderByEmployeeCodeAsc();
        int activeEmployees = (int) allUsers.stream().filter(User::isActive).count();

        int todayCheckedIn = (int) attendanceRepository.findByWorkDate(LocalDate.now()).stream()
                .filter(r -> r.getCheckInTime() != null)
                .count();

        int pendingApprovals = 0;
        if (currentUser.getRole() == Role.MANAGER && currentUser.getDepartment() != null) {
            pendingApprovals = requestRepository.findByStatusAndUserDepartmentIdOrderByCreatedAtAsc(
                    RequestStatus.PENDING_MANAGER, currentUser.getDepartment().getId()).size();
        } else if (currentUser.getRole() == Role.HR_ADMIN) {
            pendingApprovals = requestRepository.findByStatusOrderByCreatedAtAsc(RequestStatus.PENDING_HR).size();
        }

        List<AttendanceRecord> myRecords = attendanceRepository
                .findByUserIdAndWorkDateBetweenOrderByWorkDateAsc(userId, start, end);
        double myWorkedHours = round1(myRecords.stream().mapToInt(AttendanceRecord::getWorkedMinutes).sum() / 60.0);
        double myOtHours = round1(myRecords.stream()
                .mapToInt(r -> r.getOvertimeMinutes() + r.getNightOvertimeMinutes() + r.getHolidayOvertimeMinutes())
                .sum() / 60.0);

        List<AttendanceRecord> allMonthRecords = attendanceRepository.findByWorkDateBetweenOrderByWorkDateAsc(start, end);
        Map<Long, List<AttendanceRecord>> byDept = allMonthRecords.stream()
                .filter(r -> r.getUser().getDepartment() != null)
                .collect(Collectors.groupingBy(r -> r.getUser().getDepartment().getId()));

        List<DepartmentOtStat> deptStats = departmentRepository.findAll().stream()
                .map(d -> {
                    List<AttendanceRecord> recs = byDept.getOrDefault(d.getId(), List.of());
                    double otHours = round1(recs.stream()
                            .mapToInt(r -> r.getOvertimeMinutes() + r.getNightOvertimeMinutes() + r.getHolidayOvertimeMinutes())
                            .sum() / 60.0);
                    int lateCount = (int) recs.stream().filter(r -> r.getLateMinutes() > 0).count();
                    return new DepartmentOtStat(d.getName(), d.getNameJa(), otHours, lateCount);
                })
                .toList();

        return new DashboardOverviewDto(
                yearMonthStr,
                todayCheckedIn,
                activeEmployees,
                pendingApprovals,
                myWorkedHours,
                myOtHours,
                currentUser.getAnnualLeaveBalance(),
                monthlyClosingRepository.existsByYearMonth(yearMonthStr),
                deptStats
        );
    }

    private double round1(double val) {
        return Math.round(val * 10.0) / 10.0;
    }
}
