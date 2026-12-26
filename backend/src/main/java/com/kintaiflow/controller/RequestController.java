package com.kintaiflow.controller;

import com.kintaiflow.common.ApiResponse;
import com.kintaiflow.dto.RequestDtos.*;
import com.kintaiflow.security.UserPrincipal;
import com.kintaiflow.service.RequestWorkflowService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/requests")
@RequiredArgsConstructor
public class RequestController {

    private final RequestWorkflowService workflowService;

    @PostMapping
    public ApiResponse<LeaveOtRequestDto> submit(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateRequestDto dto) {
        return ApiResponse.ok("Request submitted", workflowService.submitRequest(principal.getId(), dto));
    }

    @GetMapping("/mine")
    public ApiResponse<List<LeaveOtRequestDto>> mine(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(workflowService.getMyRequests(principal.getId()));
    }

    @GetMapping("/pending")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ApiResponse<List<LeaveOtRequestDto>> pending(@AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok(workflowService.getPendingApprovals(principal.getId()));
    }

    @GetMapping("/all")
    @PreAuthorize("hasRole('HR_ADMIN')")
    public ApiResponse<List<LeaveOtRequestDto>> all() {
        return ApiResponse.ok(workflowService.getAllRequestsForHr());
    }

    @PostMapping("/{id}/approve")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ApiResponse<LeaveOtRequestDto> approve(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody(required = false) DecisionDto dto) {
        return ApiResponse.ok("Request approved", workflowService.approve(id, principal.getId(), dto));
    }

    @PostMapping("/{id}/reject")
    @PreAuthorize("hasAnyRole('MANAGER','HR_ADMIN')")
    public ApiResponse<LeaveOtRequestDto> reject(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody DecisionDto dto) {
        return ApiResponse.ok("Request rejected", workflowService.reject(id, principal.getId(), dto));
    }

    @PostMapping("/{id}/cancel")
    public ApiResponse<LeaveOtRequestDto> cancel(
            @PathVariable Long id,
            @AuthenticationPrincipal UserPrincipal principal) {
        return ApiResponse.ok("Request cancelled", workflowService.cancel(id, principal.getId()));
    }
}
