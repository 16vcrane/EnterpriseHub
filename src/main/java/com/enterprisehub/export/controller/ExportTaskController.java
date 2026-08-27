package com.enterprisehub.export.controller;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import com.enterprisehub.export.dto.ExportCreateRequest;
import com.enterprisehub.export.service.ExportTaskApplicationService;
import com.enterprisehub.export.vo.ExportDownloadVo;
import com.enterprisehub.export.vo.ExportTaskVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/exports")
@Profile("!local")
@Validated
public class ExportTaskController {

    private final ExportTaskApplicationService exportTaskService;

    public ExportTaskController(ExportTaskApplicationService exportTaskService) {
        this.exportTaskService = exportTaskService;
    }

    @PostMapping
    public ApiResponse<ExportTaskVo> create(
            @Valid @RequestBody ExportCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(exportTaskService.create(body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping
    public ApiResponse<PageResponse<ExportTaskVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                exportTaskService.page(page, size, CurrentUserResolver.currentUser()),
                request
        );
    }

    @GetMapping("/{id}/download-url")
    public ApiResponse<ExportDownloadVo> downloadUrl(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(
                exportTaskService.download(id, CurrentUserResolver.currentUser()),
                request
        );
    }
}
