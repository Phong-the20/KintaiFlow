package com.kintaiflow.service;

import com.kintaiflow.common.BusinessException;
import com.kintaiflow.dto.RequestDtos.*;
import com.kintaiflow.entity.*;
import com.kintaiflow.entity.enums.*;
import com.kintaiflow.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RequestWorkflowService {

    private static final Set<RequestType> LEAVE_TYPES = Set.of(
            RequestType.PAID_LEAVE,
            RequestType.HALF_DAY_AM,
            RequestType.HALF_DAY_PM,
            RequestType.SICK_LEAVE,
            RequestType.UNPAID_LEAVE
    );

    private static final Set<RequestType> PAID_LEAVE_TYPES = Set.of(
            RequestType.PAID_LEAVE,
            RequestType.HALF_DAY_AM,
            RequestType.HALF_DAY_PM
    );

    private final LeaveOtRequestRepository requestRepository;
    private final ApprovalHistoryRepository historyRepository;
    private final UserRepository userRepository;
    private final HolidayRepository holidayRepository;
    private final AttendanceRecordRepository attendanceRepository;
    private final AttendanceService attendanceService;
    private final AttendanceCalculationService calculationService;

    @Transactional
    public LeaveOtRequestDto submitRequest(Long userId, CreateRequestDto dto) {
        User user = findUser(userId);

        if (dto.endDate().isBefore(dto.startDate())) {
            throw new BusinessException("INVALID_DATE_RANGE", "End date must be on or after start date");
        }
        attendanceService.ensureMonthNotClosed(YearMonth.from(dto.startDate()));
        attendanceService.ensureMonthNotClosed(YearMonth.from(dto.endDate()));

        BigDecimal durationDays = validateAndCalculateDuration(dto);

        if (PAID_LEAVE_TYPES.contains(dto.requestType())
                && user.getAnnualLeaveBalance().compareTo(durationDays) < 0) {
            throw new BusinessException("INSUFFICIENT_LEAVE_BALANCE",
                    "Insufficient annual leave balance. Available: " + user.getAnnualLeaveBalance()
                            + " days, requested: " + durationDays + " days");
        }

        if (LEAVE_TYPES.contains(dto.requestType()) || dto.requestType() == RequestType.WFH) {
            boolean overlap = requestRepository.existsOverlappingRequest(
                    userId,
                    dto.startDate(),
                    dto.endDate(),
                    List.of(RequestStatus.PENDING_MANAGER, RequestStatus.PENDING_HR, RequestStatus.APPROVED)
            );
            if (overlap) {
                throw new BusinessException("OVERLAPPING_REQUEST",
                        "You already have an active or approved request in this date range");
            }
        }

        RequestStatus initialStatus = user.getRole() == Role.EMPLOYEE
                ? RequestStatus.PENDING_MANAGER
                : RequestStatus.PENDING_HR;
        Role nextApprover = initialStatus == RequestStatus.PENDING_MANAGER ? Role.MANAGER : Role.HR_ADMIN;

        LeaveOtRequest entity = LeaveOtRequest.builder()
                .user(user)
                .requestType(dto.requestType())
                .startDate(dto.startDate())
                .endDate(dto.endDate())
                .startTime(dto.startTime())
                .endTime(dto.endTime())
                .durationDays(durationDays)
                .reason(dto.reason().trim())
                .status(initialStatus)
                .currentApproverRole(nextApprover)
                .build();

        LeaveOtRequest saved = requestRepository.save(entity);
        recordHistory(saved, user, "SUBMITTED", null, initialStatus, dto.reason().trim());
        return toDto(saved);
    }

    @Transactional
    public LeaveOtRequestDto approve(Long requestId, Long actorId, DecisionDto decision) {
        LeaveOtRequest req = findRequest(requestId);
        User actor = findUser(actorId);
        String comment = decision != null && decision.comment() != null ? decision.comment().trim() : "Approved";

        if (req.getUser().getId().equals(actorId) && actor.getRole() != Role.HR_ADMIN) {
            throw new BusinessException("SELF_APPROVAL_FORBIDDEN", "You cannot approve your own request", HttpStatus.FORBIDDEN);
        }

        RequestStatus fromStatus = req.getStatus();
        if (fromStatus == RequestStatus.PENDING_MANAGER) {
            if (actor.getRole() != Role.MANAGER && actor.getRole() != Role.HR_ADMIN) {
                throw new BusinessException("FORBIDDEN", "Only Manager or HR can approve at this stage", HttpStatus.FORBIDDEN);
            }
            if (actor.getRole() == Role.MANAGER && !sameDepartment(actor, req.getUser())) {
                throw new BusinessException("FORBIDDEN", "Managers can only approve requests in their department", HttpStatus.FORBIDDEN);
            }
            req.setStatus(RequestStatus.PENDING_HR);
            req.setCurrentApproverRole(Role.HR_ADMIN);
            LeaveOtRequest saved = requestRepository.save(req);
            recordHistory(saved, actor, "MANAGER_APPROVED", fromStatus, RequestStatus.PENDING_HR, comment);
            return toDto(saved);
        }

        if (fromStatus == RequestStatus.PENDING_HR) {
            if (actor.getRole() != Role.HR_ADMIN) {
                throw new BusinessException("FORBIDDEN", "Only HR Admin can perform final approval", HttpStatus.FORBIDDEN);
            }
            attendanceService.ensureMonthNotClosed(YearMonth.from(req.getStartDate()));
            attendanceService.ensureMonthNotClosed(YearMonth.from(req.getEndDate()));
            finalizeApproval(req);
            req.setStatus(RequestStatus.APPROVED);
            req.setCurrentApproverRole(null);
            LeaveOtRequest saved = requestRepository.save(req);
            recordHistory(saved, actor, "HR_APPROVED", fromStatus, RequestStatus.APPROVED, comment);
            return toDto(saved);
        }

        throw new BusinessException("INVALID_WORKFLOW_STATE",
                "Request in status " + fromStatus + " cannot be approved");
    }

    @Transactional
    public LeaveOtRequestDto reject(Long requestId, Long actorId, DecisionDto decision) {
        LeaveOtRequest req = findRequest(requestId);
        User actor = findUser(actorId);

        if (decision == null || decision.comment() == null || decision.comment().isBlank()) {
            throw new BusinessException("REJECTION_REASON_REQUIRED", "Rejection reason is required");
        }

        RequestStatus fromStatus = req.getStatus();
        if (fromStatus == RequestStatus.PENDING_MANAGER) {
            if (actor.getRole() != Role.MANAGER && actor.getRole() != Role.HR_ADMIN) {
                throw new BusinessException("FORBIDDEN", "Only Manager or HR can reject at this stage", HttpStatus.FORBIDDEN);
            }
            if (actor.getRole() == Role.MANAGER && !sameDepartment(actor, req.getUser())) {
                throw new BusinessException("FORBIDDEN", "Managers can only reject requests in their department", HttpStatus.FORBIDDEN);
            }
        } else if (fromStatus == RequestStatus.PENDING_HR) {
            if (actor.getRole() != Role.HR_ADMIN) {
                throw new BusinessException("FORBIDDEN", "Only HR Admin can reject at this stage", HttpStatus.FORBIDDEN);
            }
        } else {
            throw new BusinessException("INVALID_WORKFLOW_STATE",
                    "Request in status " + fromStatus + " cannot be rejected");
        }

        String reason = decision.comment().trim();
        req.setStatus(RequestStatus.REJECTED);
        req.setCurrentApproverRole(null);
        req.setRejectionReason(reason);

        LeaveOtRequest saved = requestRepository.save(req);
        recordHistory(saved, actor, "REJECTED", fromStatus, RequestStatus.REJECTED, reason);
        return toDto(saved);
    }

    @Transactional
    public LeaveOtRequestDto cancel(Long requestId, Long actorId) {
        LeaveOtRequest req = findRequest(requestId);
        User actor = findUser(actorId);

        if (!req.getUser().getId().equals(actorId)) {
            throw new BusinessException("FORBIDDEN", "Only the requester can cancel this request", HttpStatus.FORBIDDEN);
        }
        RequestStatus fromStatus = req.getStatus();
        if (fromStatus != RequestStatus.PENDING_MANAGER && fromStatus != RequestStatus.PENDING_HR) {
            throw new BusinessException("INVALID_WORKFLOW_STATE", "Only pending requests can be cancelled");
        }

        req.setStatus(RequestStatus.CANCELLED);
        req.setCurrentApproverRole(null);
        LeaveOtRequest saved = requestRepository.save(req);
        recordHistory(saved, actor, "CANCELLED", fromStatus, RequestStatus.CANCELLED, "Cancelled by requester");
        return toDto(saved);
    }

    @Transactional(readOnly = true)
    public List<LeaveOtRequestDto> getMyRequests(Long userId) {
        return requestRepository.findByUserIdOrderByCreatedAtDesc(userId)
                .stream().map(this::toDto).toList();
    }

    @Transactional(readOnly = true)
    public List<LeaveOtRequestDto> getPendingApprovals(Long actorId) {
        User actor = findUser(actorId);
        if (actor.getRole() == Role.MANAGER) {
            if (actor.getDepartment() == null) {
                return List.of();
            }
            return requestRepository.findByStatusAndUserDepartmentIdOrderByCreatedAtAsc(
                    RequestStatus.PENDING_MANAGER, actor.getDepartment().getId())
                    .stream().map(this::toDto).toList();
        }
        if (actor.getRole() == Role.HR_ADMIN) {
            return requestRepository.findByStatusOrderByCreatedAtAsc(RequestStatus.PENDING_HR)
                    .stream().map(this::toDto).toList();
        }
        return List.of();
    }

    @Transactional(readOnly = true)
    public List<LeaveOtRequestDto> getAllRequestsForHr() {
        return requestRepository.findAllByOrderByCreatedAtDesc()
                .stream().map(this::toDto).toList();
    }

    private void finalizeApproval(LeaveOtRequest req) {
        User requester = req.getUser();

        // 1. Deduct paid leave balance
        if (PAID_LEAVE_TYPES.contains(req.getRequestType())) {
            if (requester.getAnnualLeaveBalance().compareTo(req.getDurationDays()) < 0) {
                throw new BusinessException("INSUFFICIENT_LEAVE_BALANCE",
                        "Requester no longer has enough annual leave balance");
            }
            requester.setAnnualLeaveBalance(requester.getAnnualLeaveBalance().subtract(req.getDurationDays()));
            userRepository.save(requester);
        }

        // 2. Apply attendance impact for Leave / Correction
        if (LEAVE_TYPES.contains(req.getRequestType())) {
            LocalDate d = req.getStartDate();
            while (!d.isAfter(req.getEndDate())) {
                if (!attendanceService.isHolidayOrWeekend(d)) {
                    LocalDate targetDate = d;
                    AttendanceRecord rec = attendanceRepository.findByUserIdAndWorkDate(requester.getId(), targetDate)
                            .orElseGet(() -> AttendanceRecord.builder()
                                    .user(requester)
                                    .workDate(targetDate)
                                    .build());
                    rec.setStatus(AttendanceStatus.ON_LEAVE);
                    rec.setNote("Approved " + req.getRequestType().name() + ": " + req.getReason());
                    attendanceRepository.save(rec);
                }
                d = d.plusDays(1);
            }
        } else if (req.getRequestType() == RequestType.ATTENDANCE_CORRECTION
                && req.getStartTime() != null && req.getEndTime() != null) {
            LocalDate date = req.getStartDate();
            AttendanceRecord rec = attendanceRepository.findByUserIdAndWorkDate(requester.getId(), date)
                    .orElseGet(() -> AttendanceRecord.builder()
                            .user(requester)
                            .workDate(date)
                            .build());
            rec.setCheckInTime(LocalDateTime.of(date, req.getStartTime()));
            rec.setCheckOutTime(LocalDateTime.of(date, req.getEndTime()));
            rec.setNote("Corrected via request #" + req.getId());
            WorkShift shift = attendanceService.resolveShift(requester);
            calculationService.calculateAndApply(rec, shift, attendanceService.isHolidayOrWeekend(date));
            attendanceRepository.save(rec);
        }
    }

    private BigDecimal validateAndCalculateDuration(CreateRequestDto dto) {
        return switch (dto.requestType()) {
            case HALF_DAY_AM, HALF_DAY_PM -> {
                if (!dto.startDate().equals(dto.endDate())) {
                    throw new BusinessException("INVALID_HALF_DAY", "Half-day leave must be for a single date");
                }
                if (attendanceService.isHolidayOrWeekend(dto.startDate())) {
                    throw new BusinessException("NON_WORKING_DAY", "Selected date is a weekend or holiday");
                }
                yield BigDecimal.valueOf(0.5);
            }
            case OVERTIME, ATTENDANCE_CORRECTION -> {
                if (!dto.startDate().equals(dto.endDate())) {
                    throw new BusinessException("INVALID_SINGLE_DATE", "Overtime / correction must be on a single date");
                }
                if (dto.startTime() == null || dto.endTime() == null || !dto.endTime().isAfter(dto.startTime())) {
                    throw new BusinessException("INVALID_TIME_RANGE", "Start time and end time are required (end > start)");
                }
                yield BigDecimal.ZERO;
            }
            case PAID_LEAVE, SICK_LEAVE, UNPAID_LEAVE, WFH -> {
                int workingDays = 0;
                LocalDate d = dto.startDate();
                while (!d.isAfter(dto.endDate())) {
                    if (!attendanceService.isHolidayOrWeekend(d)) {
                        workingDays++;
                    }
                    d = d.plusDays(1);
                }
                if (workingDays == 0) {
                    throw new BusinessException("NO_WORKING_DAYS", "Selected date range contains no working days");
                }
                yield BigDecimal.valueOf(workingDays);
            }
        };
    }

    private boolean sameDepartment(User actor, User requester) {
        return actor.getDepartment() != null
                && requester.getDepartment() != null
                && actor.getDepartment().getId().equals(requester.getDepartment().getId());
    }

    private void recordHistory(
            LeaveOtRequest req, User actor, String action,
            RequestStatus from, RequestStatus to, String comment) {
        historyRepository.save(ApprovalHistory.builder()
                .request(req)
                .actor(actor)
                .action(action)
                .fromStatus(from)
                .toStatus(to)
                .comment(comment)
                .build());
    }

    private LeaveOtRequest findRequest(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new BusinessException("REQUEST_NOT_FOUND", "Request not found", HttpStatus.NOT_FOUND));
    }

    private User findUser(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new BusinessException("USER_NOT_FOUND", "User not found", HttpStatus.NOT_FOUND));
    }

    private LeaveOtRequestDto toDto(LeaveOtRequest r) {
        List<ApprovalHistoryDto> histories = historyRepository.findByRequestIdOrderByActedAtAsc(r.getId())
                .stream()
                .map(h -> new ApprovalHistoryDto(
                        h.getId(),
                        h.getActor().getFullName(),
                        h.getActor().getRole(),
                        h.getAction(),
                        h.getFromStatus(),
                        h.getToStatus(),
                        h.getComment(),
                        h.getActedAt()
                ))
                .toList();

        return new LeaveOtRequestDto(
                r.getId(),
                r.getUser().getId(),
                r.getUser().getEmployeeCode(),
                r.getUser().getFullName(),
                r.getUser().getDepartment() != null ? r.getUser().getDepartment().getName() : null,
                r.getRequestType(),
                r.getStartDate(),
                r.getEndDate(),
                r.getStartTime(),
                r.getEndTime(),
                r.getDurationDays(),
                r.getReason(),
                r.getStatus(),
                r.getCurrentApproverRole(),
                r.getRejectionReason(),
                r.getCreatedAt(),
                histories
        );
    }
}
