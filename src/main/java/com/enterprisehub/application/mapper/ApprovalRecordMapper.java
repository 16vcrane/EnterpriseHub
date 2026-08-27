package com.enterprisehub.application.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.application.entity.ApprovalRecordEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ApprovalRecordMapper extends BaseMapper<ApprovalRecordEntity> {

    @Select("""
            select id, task_id, instance_id, application_id, operator_id, action, comment, before_status,
                   after_status, created_at
            from approval_record
            where application_id = #{applicationId}
            order by created_at asc, id asc
            """)
    List<ApprovalRecordEntity> selectByApplicationId(@Param("applicationId") Long applicationId);

    @Select("""
            select id, task_id, instance_id, application_id, operator_id, action, comment, before_status,
                   after_status, created_at
            from approval_record
            where operator_id = #{operatorId}
            order by created_at desc, id desc
            """)
    List<ApprovalRecordEntity> selectByOperatorId(@Param("operatorId") Long operatorId);
}
