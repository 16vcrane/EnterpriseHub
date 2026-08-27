package com.enterprisehub.dashboard.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.dashboard.mapper.DashboardMapper;
import com.enterprisehub.dashboard.mapper.DashboardMapper.ApplicationAggregate;
import com.enterprisehub.dashboard.vo.DashboardOverviewVo;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

class DashboardApplicationServiceTest {

    @Test
    void appliesSelfScopeToOverviewAggregates() {
        DashboardMapper mapper = mock(DashboardMapper.class);
        DepartmentMapper departmentMapper = mock(DepartmentMapper.class);
        StringRedisTemplate redisTemplate = mock(StringRedisTemplate.class);
        @SuppressWarnings("unchecked")
        ValueOperations<String, String> values = mock(ValueOperations.class);
        when(redisTemplate.opsForValue()).thenReturn(values);
        when(values.get(any())).thenReturn(null);
        when(mapper.selectApplicationAggregate(any(), any(), anyBoolean(), anyBoolean(), anyLong(), anyList()))
                .thenReturn(new ApplicationAggregate(3L, 1L, 1L, 1L, new BigDecimal("88.00")));
        when(mapper.selectReimbursedAmount(any(), any(), anyBoolean(), anyBoolean(), anyLong(), anyList()))
                .thenReturn(new BigDecimal("20.00"));
        when(mapper.selectInUseAssetCount(any(), any(), anyBoolean(), anyBoolean(), anyLong(), anyList()))
                .thenReturn(2L);
        when(mapper.selectActiveContractCount(any(), any(), anyBoolean(), anyBoolean(), anyLong(), anyList()))
                .thenReturn(1L);
        DashboardApplicationService service = new DashboardApplicationService(
                mapper,
                departmentMapper,
                redisTemplate,
                new ObjectMapper()
        );

        DashboardOverviewVo overview = service.overview(LocalDate.of(2026, 8, 25), currentUser());

        ArgumentCaptor<Boolean> allScope = ArgumentCaptor.forClass(Boolean.class);
        ArgumentCaptor<Boolean> selfScope = ArgumentCaptor.forClass(Boolean.class);
        ArgumentCaptor<Long> userId = ArgumentCaptor.forClass(Long.class);
        org.mockito.Mockito.verify(mapper).selectApplicationAggregate(
                any(), any(), allScope.capture(), selfScope.capture(), userId.capture(), anyList()
        );
        assertThat(allScope.getValue()).isFalse();
        assertThat(selfScope.getValue()).isTrue();
        assertThat(userId.getValue()).isEqualTo(7L);
        assertThat(overview.applicationCount()).isEqualTo(3L);
        assertThat(overview.reimbursedAmount()).isEqualByComparingTo("20.00");
    }

    private CurrentUser currentUser() {
        return new CurrentUser(
                7L,
                "self-user",
                "Self User",
                3L,
                "Engineering",
                "session",
                DataScope.SELF,
                Set.of("report:read"),
                Set.of("USER")
        );
    }
}
