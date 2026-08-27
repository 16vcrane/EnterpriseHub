package com.enterprisehub.ai.controller;

import com.enterprisehub.ai.dto.AiQuestionRequest;
import com.enterprisehub.ai.service.AiAnalyticsApplicationService;
import com.enterprisehub.ai.service.AiApprovalAssistApplicationService;
import com.enterprisehub.ai.service.AiKnowledgeApplicationService;
import com.enterprisehub.ai.vo.AiAnswerVo;
import com.enterprisehub.ai.vo.AiApprovalAssistVo;
import com.enterprisehub.ai.vo.AiStatisticsVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import com.enterprisehub.common.web.TraceId;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/ai")
@Profile("!local")
public class AiController {

    private final AiKnowledgeApplicationService knowledgeService;
    private final AiApprovalAssistApplicationService approvalAssistService;
    private final AiAnalyticsApplicationService analyticsService;

    public AiController(
            AiKnowledgeApplicationService knowledgeService,
            AiApprovalAssistApplicationService approvalAssistService,
            AiAnalyticsApplicationService analyticsService
    ) {
        this.knowledgeService = knowledgeService;
        this.approvalAssistService = approvalAssistService;
        this.analyticsService = analyticsService;
    }

    @PostMapping("/knowledge/ask")
    @PreAuthorize("hasAuthority('ai:ask')")
    public ApiResponse<AiAnswerVo> ask(
            @Valid @RequestBody AiQuestionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                knowledgeService.ask(body.question(), CurrentUserResolver.currentUser(), traceId(request)),
                request
        );
    }

    @PostMapping("/applications/{id}/assist")
    @PreAuthorize("hasAuthority('ai:assist')")
    public ApiResponse<AiApprovalAssistVo> assist(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(
                approvalAssistService.assist(id, CurrentUserResolver.currentUser(), traceId(request)),
                request
        );
    }

    @PostMapping("/analytics/query")
    @PreAuthorize("hasAuthority('ai:analytics')")
    public ApiResponse<AiStatisticsVo> query(
            @Valid @RequestBody AiQuestionRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                analyticsService.query(body.question(), CurrentUserResolver.currentUser(), traceId(request)),
                request
        );
    }

    private String traceId(HttpServletRequest request) {
        Object value = request.getAttribute(TraceId.REQUEST_ATTRIBUTE);
        return value == null ? null : value.toString();
    }
}
