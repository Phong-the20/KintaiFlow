package com.kintaiflow.dto;

import com.kintaiflow.entity.enums.RequestStatus;
import com.kintaiflow.entity.enums.RequestType;
import com.kintaiflow.entity.enums.Role;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public final class RequestDtos {
    private RequestDtos() {}

    public record CreateRequestDto(
            @NotNull RequestType requestType,
            @NotNull LocalDate startDate,
            @NotNull LocalDate endDate,
            LocalTime startTime,
            LocalTime endTime,
            @NotBlank @Size(max = 500) String reason
    ) {}

    public record DecisionDto(
            @Size(max = 500) String comment
    ) {}

    public record ApprovalHistoryDto(
            Long id,
            String actorName,
            Role actorRole,
            String action,
            RequestStatus fromStatus,
            RequestStatus toStatus,
            String comment,
            Instant actedAt
    ) {}

    public record LeaveOtRequestDto(
            Long id,
            Long userId,
            String employeeCode,
            String employeeName,
            String departmentName,
            RequestType requestType,
            LocalDate startDate,
            LocalDate endDate,
            LocalTime startTime,
            LocalTime endTime,
            BigDecimal durationDays,
            String reason,
            RequestStatus status,
            Role currentApproverRole,
            String rejectionReason,
            Instant createdAt,
            List<ApprovalHistoryDto> histories
    ) {}
}
