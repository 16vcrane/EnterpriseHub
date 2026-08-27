package com.enterprisehub.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.application.entity.ApprovalTaskEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ApprovalTaskMapper extends BaseMapper<ApprovalTaskEntity> {

    @Select("""
            select id, task_no, instance_id, node_id, application_id, assignee_id, assignee_role_code, status,
                   claimed_at, completed_at, due_at, created_at, updated_at, version
            from approval_task
            where assignee_id = #{userId}
              and status in ('PENDING', 'CLAIMED')
            order by created_at desc, id desc
            """)
    List<ApprovalTaskEntity> selectActiveByAssigneeId(@Param("userId") Long userId);

    @Select("""
            select id, task_no, instance_id, node_id, application_id, assignee_id, assignee_role_code, status,
                   claimed_at, completed_at, due_at, created_at, updated_at, version
            from approval_task
            where assignee_role_code is not null
              and assignee_id is null
              and status = 'PENDING'
            order by created_at desc, id desc
            """)
    List<ApprovalTaskEntity> selectUnclaimedRoleTasks();

    @Select("""
            select id, task_no, instance_id, node_id, application_id, assignee_id, assignee_role_code, status,
                   claimed_at, completed_at, due_at, created_at, updated_at, version
            from approval_task
            where application_id = #{applicationId}
            order by created_at asc, id asc
            """)
    List<ApprovalTaskEntity> selectByApplicationId(@Param("applicationId") Long applicationId);
}
