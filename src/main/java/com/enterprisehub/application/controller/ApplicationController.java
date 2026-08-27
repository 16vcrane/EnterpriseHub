package com.enterprisehub.application.controller;

import com.enterprisehub.application.domain.ApplicationStatus;
import com.enterprisehub.application.dto.ApplicationCreateRequest;
import com.enterprisehub.application.dto.ApplicationUpdateRequest;
import com.enterprisehub.application.service.ApplicationApplicationService;
import com.enterprisehub.application.vo.ApplicationDetailVo;
import com.enterprisehub.application.vo.ApplicationVo;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/applications")
@Profile("!local")
@Validated
public class ApplicationController {

    private final ApplicationApplicationService applicationService;

    public ApplicationController(ApplicationApplicationService applicationService) {
        this.applicationService = applicationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('application:read')")
    public ApiResponse<PageResponse<ApplicationVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) ApplicationStatus status,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long applicantId,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                applicationService.page(
                        page,
                        size,
                        type,
                        status,
                        departmentId,
                        applicantId,
                        CurrentUserResolver.currentUser()
                ),
                request
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('application:create')")
    public ApiResponse<ApplicationVo> create(
            @Valid @RequestBody ApplicationCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(applicationService.create(body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('application:read')")
    public ApiResponse<ApplicationDetailVo> get(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(applicationService.get(id, CurrentUserResolver.currentUser()), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('application:update')")
    public ApiResponse<ApplicationVo> update(
            @PathVariable Long id,
            @Valid @RequestBody ApplicationUpdateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(applicationService.update(id, body, CurrentUserResolver.currentUser()), request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('application:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        applicationService.delete(id, CurrentUserResolver.currentUser());
        return ApiResponseBuilder.success(null, request);
    }

    @PostMapping("/{id}/submit")
    @PreAuthorize("hasAuthority('application:submit')")
    public ApiResponse<ApplicationVo> submit(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(applicationService.submit(id, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/cancel")
    @PreAuthorize("hasAuthority('application:cancel')")
    public ApiResponse<ApplicationVo> cancel(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(applicationService.cancel(id, CurrentUserResolver.currentUser()), request);
    }
}
