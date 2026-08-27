package com.enterprisehub.security.auth;

import com.enterprisehub.security.jwt.JwtTokenService;
import com.enterprisehub.security.principal.UserPrincipal;
import com.enterprisehub.security.user.domain.UserStatus;
import com.enterprisehub.security.user.entity.UserEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import com.enterprisehub.security.user.service.PermissionCacheService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Set;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
@Profile("!local")
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenService jwtTokenService;
    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final PermissionCacheService permissionCacheService;
    private final RedisTemplate<String, Object> redisTemplate;

    public JwtAuthenticationFilter(
            JwtTokenService jwtTokenService,
            UserMapper userMapper,
            DepartmentMapper departmentMapper,
            PermissionCacheService permissionCacheService,
            RedisTemplate<String, Object> redisTemplate
    ) {
        this.jwtTokenService = jwtTokenService;
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
        this.permissionCacheService = permissionCacheService;
        this.redisTemplate = redisTemplate;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authorization = request.getHeader("Authorization");
        if (authorization != null && authorization.startsWith("Bearer ")) {
            String token = authorization.substring(7);
            try {
                Claims claims = jwtTokenService.parseClaims(token);
                Long userId = claims.get("uid", Number.class).longValue();
                String sessionId = claims.get("sid", String.class);
                if (sessionId == null || !Boolean.TRUE.equals(redisTemplate.hasKey("eh:auth:refresh:" + sessionId))) {
                    filterChain.doFilter(request, response);
                    return;
                }
                UserEntity user = userMapper.selectByIdActive(userId);
                if (user != null && user.getStatus() == UserStatus.ENABLED) {
                    Set<String> permissions = permissionCacheService.permissions(userId);
                    Set<String> roles = Set.copyOf(userMapper.selectRoleCodes(userId));
                    String departmentName = departmentMapper.selectById(user.getDepartmentId()) == null
                            ? null
                            : departmentMapper.selectById(user.getDepartmentId()).getDeptName();
                    var currentUser = new com.enterprisehub.common.web.CurrentUser(
                            user.getId(),
                            user.getUsername(),
                            user.getRealName(),
                            user.getDepartmentId(),
                            departmentName,
                            claims.get("sid", String.class),
                            permissionCacheService.dataScope(userId),
                            permissions,
                            roles
                    );
                    var authorities = permissions.stream()
                            .map(SimpleGrantedAuthority::new)
                            .map(authority -> (org.springframework.security.core.GrantedAuthority) authority)
                            .toList();
                    var principal = new UserPrincipal(currentUser, authorities);
                    var authentication = new UsernamePasswordAuthenticationToken(
                            principal,
                            null,
                            authorities
                    );
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception exception) {
                SecurityContextHolder.clearContext();
            }
        }
        filterChain.doFilter(request, response);
    }
}
