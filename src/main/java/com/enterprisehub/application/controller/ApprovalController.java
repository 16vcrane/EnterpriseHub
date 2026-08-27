package com.enterprisehub.application.controller;

import com.enterprisehub.application.dto.ApprovalActionRequest;
import com.enterprisehub.application.dto.ApprovalRejectRequest;
import com.enterprisehub.application.service.ApprovalApplicationService;
import com.enterprisehub.application.vo.ApprovalRecordVo;
import com.enterprisehub.application.vo.ApprovalTaskVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/approvals")
@Profile("!local")
@Validated
public class ApprovalController {

    private final ApprovalApplicationService approvalService;

    public ApprovalController(ApprovalApplicationService approvalService) {
        this.approvalService = approvalService;
    }

    @GetMapping("/todo")
    @PreAuthorize("hasAuthority('approval:read')")
    public ApiResponse<PageResponse<ApprovalTaskVo>> todo(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(approvalService.todo(page, size, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/history")
    @PreAuthorize("hasAuthority('approval:read')")
    public ApiResponse<PageResponse<ApprovalRecordVo>> history(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(approvalService.history(page, size, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{taskId}/claim")
    @PreAuthorize("hasAuthority('approval:claim')")
    public ApiResponse<ApprovalTaskVo> claim(@PathVariable Long taskId, HttpServletRequest request) {
        return ApiResponseBuilder.success(approvalService.claim(taskId, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{taskId}/approve")
    @PreAuthorize("hasAuthority('application:approve')")
    public ApiResponse<ApprovalTaskVo> approve(
            @PathVariable Long taskId,
            @Valid @RequestBody ApprovalActionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                approvalService.approve(taskId, body, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PostMapping("/{taskId}/reject")
    @PreAuthorize("hasAuthority('application:reject')")
    public ApiResponse<ApprovalTaskVo> reject(
            @PathVariable Long taskId,
            @Valid @RequestBody ApprovalRejectRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                approvalService.reject(taskId, body, CurrentUserResolver.currentUser()),
                request
        );
    }
}
