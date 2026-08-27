package com.enterprisehub.ai.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verifyNoInteractions;

import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.mapper.AiAnalyticsMapper;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AiAnalyticsApplicationServiceTest {

    @Test
    void rejectsDepartmentStatisticsOutsideCurrentDataScope() {
        AiAnalyticsMapper analyticsMapper = mock(AiAnalyticsMapper.class);
        DepartmentMapper departmentMapper = mock(DepartmentMapper.class);
        AiAnalyticsApplicationService service = new AiAnalyticsApplicationService(
                analyticsMapper,
                departmentMapper,
                mock(AiRateLimiter.class),
                new PromptInjectionDetector(),
                new SafeQueryIntentResolver(),
                mock(AiGenerationGateway.class),
                mock(AiQueryLogApplicationService.class)
        );

        var result = service.query("查询销售部的申请数量", departmentUser(), "trace-4");

        assertThat(result.riskFlags()).containsExactly(AiRiskFlag.OUT_OF_SCOPE_DEPARTMENT);
        assertThat(result.safeQueryCode()).isNull();
        verifyNoInteractions(analyticsMapper, departmentMapper);
    }

    private CurrentUser departmentUser() {
        return new CurrentUser(
                8L,
                "engineering-manager",
                "Engineering Manager",
                3L,
                "Engineering",
                "session",
                DataScope.DEPARTMENT,
                Set.of("ai:analytics"),
                Set.of("MANAGER")
        );
    }
}
