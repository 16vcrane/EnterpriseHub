package com.enterprisehub.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.application.entity.WorkflowDefinitionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface WorkflowDefinitionMapper extends BaseMapper<WorkflowDefinitionEntity> {

    @Select("""
            select id, definition_code, definition_name, business_type, version_no, status, description,
                   created_by, published_at, created_at, updated_at, deleted
            from workflow_definition
            where business_type = #{businessType}
              and status = 'PUBLISHED'
              and deleted = 0
            order by version_no desc, id desc
            limit 1
            """)
    WorkflowDefinitionEntity selectLatestPublishedByBusinessType(@Param("businessType") String businessType);
}
