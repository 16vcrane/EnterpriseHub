package com.enterprisehub.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.application.entity.WorkflowNodeEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WorkflowNodeMapper extends BaseMapper<WorkflowNodeEntity> {

    @Select("""
            select id, definition_id, node_code, node_name, node_type, sequence_no, assignee_type,
                   assignee_value, condition_expression, created_at, updated_at
            from workflow_node
            where definition_id = #{definitionId}
            order by sequence_no asc, id asc
            """)
    List<WorkflowNodeEntity> selectByDefinitionId(@Param("definitionId") Long definitionId);
}
