export type Role = 'EMPLOYEE' | 'MANAGER' | 'HR_ADMIN';

export type AttendanceStatus =
  | 'PRESENT'
  | 'LATE'
  | 'EARLY_LEAVE'
  | 'LATE_AND_EARLY_LEAVE'
  | 'ON_LEAVE'
  | 'HOLIDAY_WORK'
  | 'ABSENT';

export type RequestType =
  | 'PAID_LEAVE'
  | 'HALF_DAY_AM'
  | 'HALF_DAY_PM'
  | 'SICK_LEAVE'
  | 'UNPAID_LEAVE'
  | 'OVERTIME'
  | 'WFH'
  | 'ATTENDANCE_CORRECTION';

export type RequestStatus =
  | 'PENDING_MANAGER'
  | 'PENDING_HR'
  | 'APPROVED'
  | 'REJECTED'
  | 'CANCELLED';

export interface UserProfile {
  id: number;
  employeeCode: string;
  email: string;
  fullName: string;
  fullNameJa?: string;
  role: Role;
  departmentId?: number;
  departmentName?: string;
  departmentNameJa?: string;
  shiftName?: string;
  annualLeaveBalance: number;
  active: boolean;
}

export interface AttendanceRecord {
  id: number;
  userId: number;
  employeeCode: string;
  employeeName: string;
  workDate: string;
  checkInTime: string | null;
  checkOutTime: string | null;
  workedMinutes: number;
  lateMinutes: number;
  earlyLeaveMinutes: number;
  overtimeMinutes: number;
  nightOvertimeMinutes: number;
  holidayOvertimeMinutes: number;
  status: AttendanceStatus;
  note: string | null;
}

export interface MonthlySummary {
  yearMonth: string;
  closed: boolean;
  totalWorkDays: number;
  totalWorkedMinutes: number;
  totalOvertimeMinutes: number;
  totalNightOvertimeMinutes: number;
  totalHolidayOvertimeMinutes: number;
  totalLateMinutes: number;
  lateCount: number;
  records: AttendanceRecord[];
}

export interface ApprovalHistory {
  id: number;
  actorName: string;
  actorRole: Role;
  action: string;
  fromStatus: RequestStatus | null;
  toStatus: RequestStatus;
  comment: string | null;
  actedAt: string;
}

export interface LeaveOtRequest {
  id: number;
  userId: number;
  employeeCode: string;
  employeeName: string;
  departmentName: string | null;
  requestType: RequestType;
  startDate: string;
  endDate: string;
  startTime: string | null;
  endTime: string | null;
  durationDays: number;
  reason: string;
  status: RequestStatus;
  currentApproverRole: Role | null;
  rejectionReason: string | null;
  createdAt: string;
  histories: ApprovalHistory[];
}

export interface Department {
  id: number;
  code: string;
  name: string;
  nameJa: string;
  managerId: number | null;
}

export interface Holiday {
  id: number;
  holidayDate: string;
  name: string;
  nameJa: string;
  national: boolean;
}

export interface MonthlyClosing {
  id: number;
  yearMonth: string;
  closedByName: string;
  closedAt: string;
  note: string | null;
}

export interface DashboardOverview {
  yearMonth: string;
  todayCheckedInCount: number;
  totalActiveEmployees: number;
  pendingApprovalsCount: number;
  myMonthlyWorkedHours: number;
  myMonthlyOvertimeHours: number;
  myAnnualLeaveBalance: number;
  monthClosed: boolean;
  departmentStats: {
    departmentName: string;
    departmentNameJa: string;
    totalOvertimeHours: number;
    lateCount: number;
  }[];
}
