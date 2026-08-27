package com.enterprisehub.dashboard.service;

import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.dashboard.mapper.DashboardMapper;
import com.enterprisehub.dashboard.mapper.DashboardMapper.ApplicationAggregate;
import com.enterprisehub.dashboard.vo.DashboardApplicationVo;
import com.enterprisehub.dashboard.vo.DashboardDepartmentVo;
import com.enterprisehub.dashboard.vo.DashboardOverviewVo;
import com.enterprisehub.dashboard.vo.DashboardTrendVo;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.Collections;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class DashboardApplicationService {

    private static final Duration OVERVIEW_TTL = Duration.ofSeconds(60);
    private static final Duration TREND_TTL = Duration.ofMinutes(5);
    private static final String CACHE_PREFIX = "eh:dashboard:";

    private final DashboardMapper dashboardMapper;
    private final DepartmentMapper departmentMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    public DashboardApplicationService(
            DashboardMapper dashboardMapper,
            DepartmentMapper departmentMapper,
            StringRedisTemplate redisTemplate,
            ObjectMapper objectMapper
    ) {
        this.dashboardMapper = dashboardMapper;
        this.departmentMapper = departmentMapper;
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
    }

    public DashboardOverviewVo overview(LocalDate date, CurrentUser currentUser) {
        LocalDate actualDate = date == null ? LocalDate.now(ZoneOffset.UTC) : date;
        Scope scope = scope(currentUser);
        String key = CACHE_PREFIX + "overview:" + scope.cacheKey() + ":" + actualDate;
        DashboardOverviewVo cached = read(key, DashboardOverviewVo.class);
        if (cached != null) {
            return cached;
        }
        LocalDateTime startedAt = actualDate.atStartOfDay();
        LocalDateTime endedAt = actualDate.plusDays(1).atStartOfDay();
        ApplicationAggregate applications = dashboardMapper.selectApplicationAggregate(
                startedAt, endedAt, scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
        );
        DashboardOverviewVo result = new DashboardOverviewVo(
                actualDate,
                value(applications.totalCount()),
                value(applications.pendingCount()),
                value(applications.approvedCount()),
                value(applications.completedCount()),
                amount(applications.totalAmount()),
                amount(dashboardMapper.selectReimbursedAmount(
                        startedAt, endedAt, scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
                )),
                value(dashboardMapper.selectInUseAssetCount(
                        startedAt, endedAt, scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
                )),
                value(dashboardMapper.selectActiveContractCount(
                        startedAt, endedAt, scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
                ))
        );
        write(key, result, OVERVIEW_TTL);
        return result;
    }

    public List<DashboardTrendVo> trend(YearMonth month, CurrentUser currentUser) {
        YearMonth actualMonth = month == null ? YearMonth.now(ZoneOffset.UTC) : month;
        Scope scope = scope(currentUser);
        String key = CACHE_PREFIX + "trend:" + scope.cacheKey() + ":" + actualMonth;
        List<DashboardTrendVo> cached = readList(key, DashboardTrendVo.class);
        if (cached != null) {
            return cached;
        }
        YearMonth firstMonth = actualMonth.minusMonths(11);
        LocalDateTime startedAt = firstMonth.atDay(1).atStartOfDay();
        LocalDateTime endedAt = actualMonth.plusMonths(1).atDay(1).atStartOfDay();
        List<DashboardTrendVo> result = dashboardMapper.selectTrend(
                startedAt, endedAt, scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
        );
        write(key, result, TREND_TTL);
        return result;
    }

    public List<DashboardDepartmentVo> departments(LocalDate startedDate, LocalDate endedDate, CurrentUser currentUser) {
        Range range = range(startedDate, endedDate);
        Scope scope = scope(currentUser);
        return dashboardMapper.selectDepartments(
                range.startedAt(), range.endedAt(), scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
        );
    }

    public List<DashboardApplicationVo> applications(LocalDate startedDate, LocalDate endedDate, CurrentUser currentUser) {
        Range range = range(startedDate, endedDate);
        Scope scope = scope(currentUser);
        return dashboardMapper.selectApplications(
                range.startedAt(), range.endedAt(), scope.allScope(), scope.selfScope(), currentUser.id(), scope.departmentIds()
        );
    }

    public void evictCaches() {
        var keys = redisTemplate.keys(CACHE_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redisTemplate.delete(keys);
        }
    }

    private Scope scope(CurrentUser currentUser) {
        if (currentUser.dataScope() == DataScope.ALL) {
            return new Scope("ALL", true, false, Collections.emptyList());
        }
        if (currentUser.dataScope() == DataScope.SELF) {
            return new Scope("SELF:" + currentUser.id(), false, true, Collections.emptyList());
        }
        List<Long> departmentIds = departmentMapper.selectDescendantIds(currentUser.departmentId());
        return new Scope("DEPARTMENT:" + currentUser.departmentId(), false, false, departmentIds);
    }

    private Range range(LocalDate startedDate, LocalDate endedDate) {
        LocalDate start = startedDate == null ? LocalDate.now(ZoneOffset.UTC).minusMonths(1).withDayOfMonth(1) : startedDate;
        LocalDate end = endedDate == null ? LocalDate.now(ZoneOffset.UTC).plusDays(1) : endedDate.plusDays(1);
        return new Range(start.atStartOfDay(), end.atStartOfDay());
    }

    private <T> T read(String key, Class<T> type) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            return value == null ? null : objectMapper.readValue(value, type);
        } catch (Exception exception) {
            redisTemplate.delete(key);
            return null;
        }
    }

    private <T> List<T> readList(String key, Class<T> type) {
        try {
            String value = redisTemplate.opsForValue().get(key);
            if (value == null) {
                return null;
            }
            return objectMapper.readerForListOf(type).readValue(value);
        } catch (Exception exception) {
            redisTemplate.delete(key);
            return null;
        }
    }

    private void write(String key, Object value, Duration ttl) {
        try {
            redisTemplate.opsForValue().set(key, objectMapper.writeValueAsString(value), ttl);
        } catch (Exception exception) {
            // Dashboard remains available when Redis is temporarily unavailable.
        }
    }

    private long value(Long value) {
        return value == null ? 0L : value;
    }

    private BigDecimal amount(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private record Scope(String cacheKey, boolean allScope, boolean selfScope, List<Long> departmentIds) {
    }

    private record Range(LocalDateTime startedAt, LocalDateTime endedAt) {
    }
}
