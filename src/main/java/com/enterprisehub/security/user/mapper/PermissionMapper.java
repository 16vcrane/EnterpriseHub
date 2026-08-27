package com.enterprisehub.security.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.security.user.entity.PermissionEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface PermissionMapper extends BaseMapper<PermissionEntity> {

    @Select("""
            select id, permission_code, permission_name, resource_type, http_method, path_pattern,
                   description, created_at, updated_at, deleted
            from sys_permission
            where deleted = 0
            order by id asc
            """)
    List<PermissionEntity> selectAllActive();
}
