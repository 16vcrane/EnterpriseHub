package com.enterprisehub.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.application.entity.WorkflowInstanceEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WorkflowInstanceMapper extends BaseMapper<WorkflowInstanceEntity> {

    @Select("""
            select id, instance_no, definition_id, application_id, status, current_node_code, started_at,
                   finished_at, created_at, updated_at, version
            from workflow_instance
            where application_id = #{applicationId}
            limit 1
            """)
    WorkflowInstanceEntity selectByApplicationId(@Param("applicationId") Long applicationId);
}
