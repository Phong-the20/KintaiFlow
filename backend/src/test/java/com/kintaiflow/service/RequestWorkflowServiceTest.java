package com.kintaiflow.service;

import com.kintaiflow.common.BusinessException;
import com.kintaiflow.dto.RequestDtos.*;
import com.kintaiflow.entity.*;
import com.kintaiflow.entity.enums.*;
import com.kintaiflow.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class RequestWorkflowServiceTest {

    @Mock private LeaveOtRequestRepository requestRepository;
    @Mock private ApprovalHistoryRepository historyRepository;
    @Mock private UserRepository userRepository;
    @Mock private HolidayRepository holidayRepository;
    @Mock private AttendanceRecordRepository attendanceRepository;
    @Mock private AttendanceService attendanceService;
    @Mock private AttendanceCalculationService calculationService;

    @InjectMocks
    private RequestWorkflowService workflowService;

    private Department engDept;
    private User employee;
    private User manager;
    private User hrAdmin;

    @BeforeEach
    void setUp() {
        engDept = Department.builder().id(1L).code("ENG").name("Engineering").nameJa("開発部").build();
        employee = User.builder()
                .id(10L).employeeCode("EMP003").fullName("Phong").role(Role.EMPLOYEE)
                .department(engDept).annualLeaveBalance(BigDecimal.valueOf(5.0)).build();
        manager = User.builder()
                .id(20L).employeeCode("EMP002").fullName("Tanaka").role(Role.MANAGER)
                .department(engDept).annualLeaveBalance(BigDecimal.valueOf(10.0)).build();
        hrAdmin = User.builder()
                .id(30L).employeeCode("EMP001").fullName("Sato").role(Role.HR_ADMIN)
                .annualLeaveBalance(BigDecimal.valueOf(15.0)).build();
    }

    @Test
    @DisplayName("Employee paid leave request starts at PENDING_MANAGER and advances through 2-level approval")
    void twoLevelApprovalSuccess() {
        LocalDate monday = LocalDate.of(2027, 1, 4);
        CreateRequestDto dto = new CreateRequestDto(
                RequestType.PAID_LEAVE, monday, monday, null, null, "Family matter");

        when(userRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(attendanceService.isHolidayOrWeekend(monday)).thenReturn(false);
        when(requestRepository.existsOverlappingRequest(any(), any(), any(), any())).thenReturn(false);
        when(requestRepository.save(any())).thenAnswer(inv -> {
            LeaveOtRequest r = inv.getArgument(0);
            if (r.getId() == null) r.setId(100L);
            return r;
        });
        when(historyRepository.findByRequestIdOrderByActedAtAsc(100L)).thenReturn(List.of());

        LeaveOtRequestDto submitted = workflowService.submitRequest(10L, dto);
        assertThat(submitted.status()).isEqualTo(RequestStatus.PENDING_MANAGER);
        assertThat(submitted.durationDays()).isEqualByComparingTo("1.0");

        // Level 1: Manager approves
        LeaveOtRequest stored = LeaveOtRequest.builder()
                .id(100L).user(employee).requestType(RequestType.PAID_LEAVE)
                .startDate(monday).endDate(monday).durationDays(BigDecimal.ONE)
                .reason("Family matter").status(RequestStatus.PENDING_MANAGER)
                .currentApproverRole(Role.MANAGER).build();
        when(requestRepository.findById(100L)).thenReturn(Optional.of(stored));
        when(userRepository.findById(20L)).thenReturn(Optional.of(manager));

        LeaveOtRequestDto afterMgr = workflowService.approve(100L, 20L, new DecisionDto("OK"));
        assertThat(afterMgr.status()).isEqualTo(RequestStatus.PENDING_HR);
        assertThat(afterMgr.currentApproverRole()).isEqualTo(Role.HR_ADMIN);

        // Level 2: HR final approves & deducts balance
        when(userRepository.findById(30L)).thenReturn(Optional.of(hrAdmin));
        when(attendanceRepository.findByUserIdAndWorkDate(10L, monday)).thenReturn(Optional.empty());

        LeaveOtRequestDto afterHr = workflowService.approve(100L, 30L, new DecisionDto("Final OK"));
        assertThat(afterHr.status()).isEqualTo(RequestStatus.APPROVED);
        assertThat(employee.getAnnualLeaveBalance()).isEqualByComparingTo("4.0");
        verify(attendanceRepository, times(1)).save(any(AttendanceRecord.class));
    }

    @Test
    @DisplayName("Submitting paid leave exceeding balance throws INSUFFICIENT_LEAVE_BALANCE")
    void insufficientLeaveBalanceRejected() {
        LocalDate monday = LocalDate.of(2027, 1, 4);
        LocalDate friday = LocalDate.of(2027, 1, 8);
        employee.setAnnualLeaveBalance(BigDecimal.valueOf(2.0));

        when(userRepository.findById(10L)).thenReturn(Optional.of(employee));
        when(attendanceService.isHolidayOrWeekend(any())).thenReturn(false);

        CreateRequestDto dto = new CreateRequestDto(
                RequestType.PAID_LEAVE, monday, friday, null, null, "Long trip");

        assertThatThrownBy(() -> workflowService.submitRequest(10L, dto))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Insufficient annual leave balance");
    }

    @Test
    @DisplayName("Rejecting a request without reason throws REJECTION_REASON_REQUIRED")
    void rejectWithoutReasonThrows() {
        LeaveOtRequest stored = LeaveOtRequest.builder()
                .id(101L).user(employee).status(RequestStatus.PENDING_MANAGER).build();
        when(requestRepository.findById(101L)).thenReturn(Optional.of(stored));
        when(userRepository.findById(20L)).thenReturn(Optional.of(manager));

        assertThatThrownBy(() -> workflowService.reject(101L, 20L, new DecisionDto("  ")))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Rejection reason is required");
    }
}
