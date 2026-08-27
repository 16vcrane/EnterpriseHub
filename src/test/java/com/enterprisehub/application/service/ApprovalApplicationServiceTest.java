package com.enterprisehub.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.enterprisehub.application.mapper.ApprovalRecordMapper;
import com.enterprisehub.application.mapper.ApprovalTaskMapper;
import com.enterprisehub.application.mapper.BusinessApplicationMapper;
import com.enterprisehub.application.mapper.WorkflowInstanceMapper;
import com.enterprisehub.application.mapper.WorkflowNodeMapper;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.observability.OperationalMetrics;
import com.enterprisehub.outbox.service.OutboxEventService;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class ApprovalApplicationServiceTest {

    @Test
    void emptyTodoPageDoesNotCallSelectBatchIdsWithEmptyList() {
        ApprovalTaskMapper approvalTaskMapper = mock(ApprovalTaskMapper.class);
        BusinessApplicationMapper applicationMapper = mock(BusinessApplicationMapper.class);
        when(approvalTaskMapper.selectActiveByAssigneeId(7L)).thenReturn(List.of());
        when(approvalTaskMapper.selectUnclaimedRoleTasks()).thenReturn(List.of());
        ApprovalApplicationService service = new ApprovalApplicationService(
                approvalTaskMapper,
                mock(ApprovalRecordMapper.class),
                applicationMapper,
                mock(WorkflowInstanceMapper.class),
                mock(WorkflowNodeMapper.class),
                mock(DepartmentMapper.class),
                mock(UserMapper.class),
                mock(BusinessNumberGenerator.class),
                mock(OutboxEventService.class),
                mock(OperationalMetrics.class)
        );

        var result = service.todo(1, 20, currentUser());

        assertThat(result.records()).isEmpty();
        assertThat(result.total()).isZero();
        verify(applicationMapper, never()).selectBatchIds(List.of());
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
                Set.of("approval:read"),
                Set.of("USER")
        );
    }
}
