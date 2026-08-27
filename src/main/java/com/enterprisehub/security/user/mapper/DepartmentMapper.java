package com.enterprisehub.security.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface DepartmentMapper extends BaseMapper<DepartmentEntity> {

    @Select("""
            select id, parent_id, dept_code, dept_name, leader_id, sort_no, status,
                   created_at, updated_at, deleted, version
            from sys_department
            where deleted = 0
            order by sort_no asc, id asc
            """)
    List<DepartmentEntity> selectAllActive();

    @Select("""
            with recursive department_tree as (
                select id
                from sys_department
                where id = #{departmentId} and deleted = 0
                union all
                select child.id
                from sys_department child
                join department_tree parent on child.parent_id = parent.id
                where child.deleted = 0
            )
            select id from department_tree
            """)
    List<Long> selectDescendantIds(@Param("departmentId") Long departmentId);
}
