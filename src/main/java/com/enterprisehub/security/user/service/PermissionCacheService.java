package com.enterprisehub.security.user.service;

import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.entity.RoleEntity;
import com.enterprisehub.security.user.mapper.RoleMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import java.time.Duration;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Profile("!local")
public class PermissionCacheService {

    private static final String PERMISSION_KEY_PREFIX = "eh:user:permissions:";
    private static final Duration TTL = Duration.ofMinutes(30);

    private final RedisTemplate<String, Object> redisTemplate;
    private final UserMapper userMapper;
    private final RoleMapper roleMapper;

    public PermissionCacheService(
            RedisTemplate<String, Object> redisTemplate,
            UserMapper userMapper,
            RoleMapper roleMapper
    ) {
        this.redisTemplate = redisTemplate;
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
    }

    public Set<String> permissions(Long userId) {
        String key = key(userId);
        Set<Object> cached = redisTemplate.opsForSet().members(key);
        if (cached != null && !cached.isEmpty()) {
            Set<String> result = new HashSet<>();
            cached.forEach(value -> result.add(value.toString()));
            return result;
        }
        Set<String> result = new HashSet<>(userMapper.selectPermissionCodes(userId));
        if (!result.isEmpty()) {
            redisTemplate.opsForSet().add(key, result.toArray());
            redisTemplate.expire(key, TTL);
        }
        return result;
    }

    public DataScope dataScope(Long userId) {
        List<RoleEntity> roles = roleMapper.selectByUserId(userId);
        return roles.stream()
                .map(RoleEntity::getDataScope)
                .reduce(DataScope.SELF, DataScope::max);
    }

    public void evict(Long userId) {
        redisTemplate.delete(key(userId));
    }

    public void evictUsersByRole(Long roleId) {
        userMapper.selectUserIdsByRoleId(roleId).forEach(this::evict);
    }

    public static String key(Long userId) {
        return PERMISSION_KEY_PREFIX + userId;
    }
}
