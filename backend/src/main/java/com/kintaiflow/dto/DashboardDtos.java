package com.kintaiflow.dto;

import java.math.BigDecimal;
import java.util.List;

public final class DashboardDtos {
    private DashboardDtos() {}

    public record DepartmentOtStat(
            String departmentName,
            String departmentNameJa,
            double totalOvertimeHours,
            int lateCount
    ) {}

    public record DashboardOverviewDto(
            String yearMonth,
            int todayCheckedInCount,
            int totalActiveEmployees,
            int pendingApprovalsCount,
            double myMonthlyWorkedHours,
            double myMonthlyOvertimeHours,
            BigDecimal myAnnualLeaveBalance,
            boolean monthClosed,
            List<DepartmentOtStat> departmentStats
    ) {}
}
