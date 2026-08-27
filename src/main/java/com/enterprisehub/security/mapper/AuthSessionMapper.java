package com.enterprisehub.security.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.enterprisehub.security.entity.AuthSessionEntity;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AuthSessionMapper extends BaseMapper<AuthSessionEntity> {

    @Select("""
            select id, session_id, user_id, refresh_token_hash, device_info, ip,
                   expires_at, revoked_at, created_at
            from auth_session
            where session_id = #{sessionId}
            limit 1
            """)
    AuthSessionEntity selectBySessionId(String sessionId);
}
