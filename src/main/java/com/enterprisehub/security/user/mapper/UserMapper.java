package com.enterprisehub.security.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.security.user.entity.UserEntity;
import java.util.List;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface UserMapper extends BaseMapper<UserEntity> {

    @Select("""
            select u.id, u.username, u.password_hash, u.real_name, u.phone, u.email, u.department_id,
                   u.status, u.last_login_at, u.created_at, u.updated_at, u.deleted, u.version
            from sys_user u
            where u.username = #{username} and u.deleted = 0
            limit 1
            """)
    UserEntity selectByUsername(@Param("username") String username);

    @Select("""
            select u.id, u.username, u.password_hash, u.real_name, u.phone, u.email, u.department_id,
                   u.status, u.last_login_at, u.created_at, u.updated_at, u.deleted, u.version
            from sys_user u
            where u.id = #{id} and u.deleted = 0
            limit 1
            """)
    UserEntity selectByIdActive(@Param("id") Long id);

    @Select("""
            select distinct p.permission_code
            from sys_user_role ur
            join sys_role r on r.id = ur.role_id and r.deleted = 0 and r.status = 'ENABLED'
            join sys_role_permission rp on rp.role_id = r.id
            join sys_permission p on p.id = rp.permission_id and p.deleted = 0
            where ur.user_id = #{userId}
            """)
    List<String> selectPermissionCodes(@Param("userId") Long userId);

    @Select("""
            select distinct r.role_code
            from sys_user_role ur
            join sys_role r on r.id = ur.role_id and r.deleted = 0 and r.status = 'ENABLED'
            where ur.user_id = #{userId}
            """)
    List<String> selectRoleCodes(@Param("userId") Long userId);

    @Select("""
            select distinct ur.user_id
            from sys_user_role ur
            where ur.role_id = #{roleId}
            """)
    List<Long> selectUserIdsByRoleId(@Param("roleId") Long roleId);

    @Select("""
            <script>
            select id
            from sys_user
            where deleted = 0
              and department_id in
              <foreach collection='departmentIds' item='departmentId' open='(' separator=',' close=')'>
                #{departmentId}
              </foreach>
            </script>
            """)
    List<Long> selectIdsByDepartmentIds(@Param("departmentIds") List<Long> departmentIds);
}
