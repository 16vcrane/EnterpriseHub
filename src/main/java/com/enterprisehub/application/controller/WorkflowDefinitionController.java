package com.enterprisehub.application.controller;

import com.enterprisehub.application.dto.WorkflowDefinitionCreateRequest;
import com.enterprisehub.application.service.WorkflowDefinitionApplicationService;
import com.enterprisehub.application.vo.WorkflowDefinitionVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/workflow/definitions")
@Profile("!local")
public class WorkflowDefinitionController {

    private final WorkflowDefinitionApplicationService workflowDefinitionService;

    public WorkflowDefinitionController(WorkflowDefinitionApplicationService workflowDefinitionService) {
        this.workflowDefinitionService = workflowDefinitionService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('workflow:read')")
    public ApiResponse<List<WorkflowDefinitionVo>> list(HttpServletRequest request) {
        return ApiResponseBuilder.success(workflowDefinitionService.list(), request);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('workflow:create')")
    public ApiResponse<WorkflowDefinitionVo> create(
            @Valid @RequestBody WorkflowDefinitionCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                workflowDefinitionService.create(body, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PostMapping("/{id}/publish")
    @PreAuthorize("hasAuthority('workflow:publish')")
    public ApiResponse<WorkflowDefinitionVo> publish(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(workflowDefinitionService.publish(id), request);
    }
}
