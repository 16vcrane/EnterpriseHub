package com.enterprisehub.ai.service;

import com.enterprisehub.ai.domain.AiModelTimeoutException;
import com.enterprisehub.ai.domain.AiQueryType;
import com.enterprisehub.ai.domain.AiRiskFlag;
import com.enterprisehub.ai.domain.SafeQueryCode;
import com.enterprisehub.ai.mapper.AiAnalyticsMapper;
import com.enterprisehub.ai.vo.AiSourceVo;
import com.enterprisehub.ai.vo.AiStatisticRowVo;
import com.enterprisehub.ai.vo.AiStatisticsVo;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import java.time.Clock;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class AiAnalyticsApplicationService {

    private static final Pattern EXPLICIT_DEPARTMENT = Pattern.compile("([\\p{IsHan}A-Za-z]{2,20}(?:部门|部|中心))");

    private final AiAnalyticsMapper analyticsMapper;
    private final DepartmentMapper departmentMapper;
    private final AiRateLimiter rateLimiter;
    private final PromptInjectionDetector promptInjectionDetector;
    private final SafeQueryIntentResolver intentResolver;
    private final AiGenerationGateway generationGateway;
    private final AiQueryLogApplicationService queryLogService;
    private final Clock clock;

    @Autowired
    public AiAnalyticsApplicationService(
            AiAnalyticsMapper analyticsMapper,
            DepartmentMapper departmentMapper,
            AiRateLimiter rateLimiter,
            PromptInjectionDetector promptInjectionDetector,
            SafeQueryIntentResolver intentResolver,
            AiGenerationGateway generationGateway,
            AiQueryLogApplicationService queryLogService
    ) {
        this(
                analyticsMapper,
                departmentMapper,
                rateLimiter,
                promptInjectionDetector,
                intentResolver,
                generationGateway,
                queryLogService,
                Clock.systemUTC()
        );
    }

    AiAnalyticsApplicationService(
            AiAnalyticsMapper analyticsMapper,
            DepartmentMapper departmentMapper,
            AiRateLimiter rateLimiter,
            PromptInjectionDetector promptInjectionDetector,
            SafeQueryIntentResolver intentResolver,
            AiGenerationGateway generationGateway,
            AiQueryLogApplicationService queryLogService,
            Clock clock
    ) {
        this.analyticsMapper = analyticsMapper;
        this.departmentMapper = departmentMapper;
        this.rateLimiter = rateLimiter;
        this.promptInjectionDetector = promptInjectionDetector;
        this.intentResolver = intentResolver;
        this.generationGateway = generationGateway;
        this.queryLogService = queryLogService;
        this.clock = clock;
    }

    public AiStatisticsVo query(String question, CurrentUser currentUser, String traceId) {
        long startedAt = System.nanoTime();
        rateLimiter.check(currentUser.id());
        List<AiRiskFlag> riskFlags = new ArrayList<>();
        if (promptInjectionDetector.isPromptInjection(question)) {
            riskFlags.add(AiRiskFlag.PROMPT_INJECTION);
            return recordAndReturn(
                    currentUser,
                    question,
                    null,
                    "PROMPT_GUARD",
                    "检测到可能改变系统约束的指令，无法执行统计查询。",
                    List.of(),
                    List.of(),
                    riskFlags,
                    traceId,
                    startedAt
            );
        }
        if (requestsOutOfScopeDepartment(question, currentUser)) {
            riskFlags.add(AiRiskFlag.OUT_OF_SCOPE_DEPARTMENT);
            return recordAndReturn(
                    currentUser,
                    question,
                    null,
                    "SCOPE_GUARD",
                    "请求涉及当前数据范围外的部门，无法执行统计查询。",
                    List.of(),
                    List.of(),
                    riskFlags,
                    traceId,
                    startedAt
            );
        }
        Optional<SafeQueryCode> resolved = intentResolver.resolve(question);
        if (resolved.isEmpty()) {
            riskFlags.add(AiRiskFlag.UNSUPPORTED_QUERY);
            return recordAndReturn(
                    currentUser,
                    question,
                    null,
                    "ANALYTICS_UNSUPPORTED",
                    "该问题未映射到受支持的安全统计查询。当前仅支持申请、费用、合同到期和资产状态统计。",
                    List.of(),
                    List.of(),
                    riskFlags,
                    traceId,
                    startedAt
            );
        }
        SafeQueryCode safeQueryCode = resolved.get();
        Scope scope = scope(currentUser);
        List<AiStatisticRowVo> rows = execute(safeQueryCode, scope);
        List<AiSourceVo> sources = List.of(new AiSourceVo(
                "SAFE_QUERY_CODE:" + safeQueryCode.name(),
                safeQueryCode.name(),
                "固定 SQL 已按当前用户的数据范围执行。"
        ));
        String fallback = rows.isEmpty()
                ? "在当前数据范围内未查询到结果。"
                : "已使用固定安全统计查询 " + safeQueryCode.name() + " 返回 " + rows.size() + " 个结果分组。";
        String summary;
        try {
            summary = generationGateway.generate(fallback);
        } catch (AiModelTimeoutException exception) {
            riskFlags.add(AiRiskFlag.MODEL_TIMEOUT);
            summary = "AI 服务暂时不可用，以下为固定 SQL 返回的原始聚合结果。";
        }
        return recordAndReturn(
                currentUser,
                question,
                safeQueryCode,
                "ANALYTICS_" + safeQueryCode.name(),
                summary,
                rows,
                sources,
                riskFlags,
                traceId,
                startedAt
        );
    }

    private List<AiStatisticRowVo> execute(SafeQueryCode code, Scope scope) {
        LocalDate today = LocalDate.now(clock);
        List<AiStatisticRowVo> result = switch (code) {
            case APPLICATION_COUNT_BY_DEPARTMENT -> analyticsMapper.applicationCountByDepartment(
                    scope.allScope(), scope.selfScope(), scope.userId(), scope.departmentIds()
            );
            case APPLICATION_AMOUNT_BY_TYPE -> analyticsMapper.applicationAmountByType(
                    scope.allScope(), scope.selfScope(), scope.userId(), scope.departmentIds()
            );
            case EXPENSE_AMOUNT_BY_MONTH -> analyticsMapper.expenseAmountByMonth(
                    today.minusMonths(11).withDayOfMonth(1),
                    today.plusDays(1),
                    scope.allScope(),
                    scope.selfScope(),
                    scope.userId(),
                    scope.departmentIds()
            );
            case CONTRACT_EXPIRING_COUNT -> analyticsMapper.contractExpiringCount(
                    today,
                    today.plusDays(90),
                    scope.allScope(),
                    scope.selfScope(),
                    scope.userId(),
                    scope.departmentIds()
            );
            case ASSET_STATUS_SUMMARY -> analyticsMapper.assetStatusSummary(
                    scope.allScope(), scope.selfScope(), scope.userId(), scope.departmentIds()
            );
        };
        return result == null ? List.of() : List.copyOf(result);
    }

    private AiStatisticsVo recordAndReturn(
            CurrentUser currentUser,
            String question,
            SafeQueryCode safeQueryCode,
            String intentCode,
            String summary,
            List<AiStatisticRowVo> rows,
            List<AiSourceVo> sources,
            List<AiRiskFlag> riskFlags,
            String traceId,
            long startedAt
    ) {
        queryLogService.record(
                currentUser,
                AiQueryType.ANALYTICS,
                question,
                intentCode,
                safeQueryCode,
                summary,
                sources,
                riskFlags,
                elapsedMillis(startedAt)
        );
        return new AiStatisticsVo(
                safeQueryCode,
                summary,
                rows,
                sources,
                List.copyOf(riskFlags),
                traceId
        );
    }

    private Scope scope(CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return new Scope(true, false, currentUser.id(), List.of());
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return new Scope(false, true, currentUser.id(), List.of());
        }
        List<Long> departmentIds = departmentMapper.selectDescendantIds(currentUser.departmentId());
        return new Scope(false, false, currentUser.id(), departmentIds.isEmpty() ? List.of(-1L) : departmentIds);
    }

    private boolean requestsOutOfScopeDepartment(String question, CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return false;
        }
        Matcher matcher = EXPLICIT_DEPARTMENT.matcher(question == null ? "" : question);
        while (matcher.find()) {
            String target = matcher.group(1);
            if (isGenericDepartmentReference(target)) {
                continue;
            }
            if (!target.equals(currentUser.departmentName())) {
                return true;
            }
        }
        return false;
    }

    private boolean isGenericDepartmentReference(String target) {
        String normalized = target.toLowerCase(Locale.ROOT);
        return normalized.equals("按部门")
                || normalized.equals("本部门")
                || normalized.equals("当前部门")
                || normalized.equals("自己部门")
                || normalized.equals("各部门")
                || normalized.equals("部门");
    }

    private long elapsedMillis(long startedAt) {
        return (System.nanoTime() - startedAt) / 1_000_000;
    }

    private record Scope(boolean allScope, boolean selfScope, Long userId, List<Long> departmentIds) {
    }
}
