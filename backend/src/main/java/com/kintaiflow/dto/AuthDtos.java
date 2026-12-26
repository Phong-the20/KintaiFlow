package com.kintaiflow.dto;

import com.kintaiflow.entity.enums.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(
            @NotBlank @Email String email,
            @NotBlank String password
    ) {}

    public record RefreshRequest(@NotBlank String refreshToken) {}

    public record ChangePasswordRequest(
            @NotBlank String currentPassword,
            @NotBlank @Size(min = 6, max = 100) String newPassword
    ) {}

    public record UserProfileDto(
            Long id,
            String employeeCode,
            String email,
            String fullName,
            String fullNameJa,
            Role role,
            Long departmentId,
            String departmentName,
            String departmentNameJa,
            String shiftName,
            BigDecimal annualLeaveBalance,
            boolean active
    ) {}

    public record AuthResponse(
            String accessToken,
            String refreshToken,
            UserProfileDto user
    ) {}
}
