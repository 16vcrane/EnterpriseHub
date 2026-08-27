package com.enterprisehub.audit.controller;

import com.enterprisehub.audit.service.AuditLogApplicationService;
import com.enterprisehub.audit.vo.AuditLogVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.time.LocalDateTime;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/audit-logs")
@Profile("!local")
@Validated
public class AuditLogController {

    private final AuditLogApplicationService auditLogService;

    public AuditLogController(AuditLogApplicationService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('audit:read')")
    public ApiResponse<PageResponse<AuditLogVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) Long userId,
            @RequestParam(required = false) String module,
            @RequestParam(required = false) String resourceType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startedAt,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endedAt,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                auditLogService.page(
                        page,
                        size,
                        userId,
                        module,
                        resourceType,
                        startedAt,
                        endedAt,
                        CurrentUserResolver.currentUser()
                ),
                request
        );
    }
}
