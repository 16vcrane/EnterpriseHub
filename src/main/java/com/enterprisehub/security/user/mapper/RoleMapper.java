package com.enterprisehub.security.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.entity.RoleEntity;
import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface RoleMapper extends BaseMapper<RoleEntity> {

    @Select("""
            select r.id, r.role_code, r.role_name, r.description, r.data_scope, r.status,
                   r.created_at, r.updated_at, r.deleted, r.version
            from sys_role r
            join sys_user_role ur on ur.role_id = r.id
            where ur.user_id = #{userId} and r.deleted = 0 and r.status = 'ENABLED'
            """)
    List<RoleEntity> selectByUserId(@Param("userId") Long userId);

    @Delete("delete from sys_user_role where user_id = #{userId}")
    int deleteUserRoles(@Param("userId") Long userId);

    @Insert("insert into sys_user_role(user_id, role_id, created_at) values(#{userId}, #{roleId}, now(3))")
    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    @Delete("delete from sys_role_permission where role_id = #{roleId}")
    int deleteRolePermissions(@Param("roleId") Long roleId);

    @Insert("insert into sys_role_permission(role_id, permission_id, created_at) values(#{roleId}, #{permissionId}, now(3))")
    int insertRolePermission(@Param("roleId") Long roleId, @Param("permissionId") Long permissionId);
}
