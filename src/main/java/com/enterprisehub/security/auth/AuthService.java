package com.enterprisehub.security.auth;

import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.exception.BusinessException;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.common.web.CurrentUser;
import com.enterprisehub.observability.OperationalMetrics;
import com.enterprisehub.security.entity.AuthSessionEntity;
import com.enterprisehub.security.jwt.EnterpriseJwtProperties;
import com.enterprisehub.security.jwt.JwtTokenService;
import com.enterprisehub.security.jwt.RefreshTokenCodec;
import com.enterprisehub.security.mapper.AuthSessionMapper;
import com.enterprisehub.security.principal.UserPrincipal;
import com.enterprisehub.security.user.domain.DataScope;
import com.enterprisehub.security.user.domain.UserStatus;
import com.enterprisehub.security.user.dto.LoginRequest;
import com.enterprisehub.security.user.dto.RefreshRequest;
import com.enterprisehub.security.user.entity.DepartmentEntity;
import com.enterprisehub.security.user.entity.UserEntity;
import com.enterprisehub.security.user.mapper.DepartmentMapper;
import com.enterprisehub.security.user.mapper.UserMapper;
import com.enterprisehub.security.user.service.PermissionCacheService;
import com.enterprisehub.security.user.vo.AuthTokenVo;
import com.enterprisehub.security.user.vo.CurrentUserVo;
import java.time.LocalDateTime;
import java.time.Duration;
import java.util.HashSet;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile("!local")
public class AuthService {

    private static final int MAX_LOGIN_FAILURES = 5;
    private static final Duration LOGIN_FAILURE_TTL = Duration.ofMinutes(15);

    private final UserMapper userMapper;
    private final DepartmentMapper departmentMapper;
    private final AuthSessionMapper authSessionMapper;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService jwtTokenService;
    private final EnterpriseJwtProperties properties;
    private final RedisTemplate<String, Object> redisTemplate;
    private final PermissionCacheService permissionCacheService;
    private final OperationalMetrics operationalMetrics;

    public AuthService(
            UserMapper userMapper,
            DepartmentMapper departmentMapper,
            AuthSessionMapper authSessionMapper,
            PasswordEncoder passwordEncoder,
            JwtTokenService jwtTokenService,
            EnterpriseJwtProperties properties,
            RedisTemplate<String, Object> redisTemplate,
            PermissionCacheService permissionCacheService,
            OperationalMetrics operationalMetrics
    ) {
        this.userMapper = userMapper;
        this.departmentMapper = departmentMapper;
        this.authSessionMapper = authSessionMapper;
        this.passwordEncoder = passwordEncoder;
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.redisTemplate = redisTemplate;
        this.permissionCacheService = permissionCacheService;
        this.operationalMetrics = operationalMetrics;
    }

    @Transactional
    public AuthTokenVo login(LoginRequest request, String ip) {
        if (loginFailures(request.username()) >= MAX_LOGIN_FAILURES) {
            operationalMetrics.login("rate_limited");
            throw new BusinessException(ErrorCode.RATE_LIMITED, "too many login attempts");
        }
        UserEntity user = userMapper.selectByUsername(request.username());
        if (user == null || user.getStatus() != UserStatus.ENABLED) {
            throw invalidCredentials(request.username());
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw invalidCredentials(request.username());
        }
        String sessionId = UUID.randomUUID().toString();
        String refreshToken = RefreshTokenCodec.issue(sessionId);
        AuthSessionEntity session = new AuthSessionEntity();
        session.setSessionId(sessionId);
        session.setUserId(user.getId());
        session.setRefreshTokenHash(RefreshTokenCodec.hash(RefreshTokenCodec.rawToken(refreshToken)));
        session.setDeviceInfo(request.deviceInfo());
        session.setIp(ip);
        session.setExpiresAt(LocalDateTime.now().plus(properties.refreshTokenTtl()));
        session.setCreatedAt(LocalDateTime.now());
        authSessionMapper.insert(session);
        redisTemplate.opsForValue().set(
                refreshKey(sessionId),
                session.getRefreshTokenHash(),
                properties.refreshTokenTtl()
        );
        user.setLastLoginAt(LocalDateTime.now());
        userMapper.updateById(user);
        redisTemplate.delete(loginFailureKey(request.username()));
        AuthTokenVo result = new AuthTokenVo(
                jwtTokenService.createAccessToken(user.getId(), user.getUsername(), sessionId),
                refreshToken,
                properties.accessTokenTtl().toSeconds(),
                user.getId(),
                user.getUsername(),
                user.getRealName()
        );
        operationalMetrics.login("success");
        return result;
    }

    public AuthTokenVo refresh(RefreshRequest request) {
        String sessionId = RefreshTokenCodec.sessionId(request.refreshToken());
        String rawToken = RefreshTokenCodec.rawToken(request.refreshToken());
        if (sessionId == null || rawToken == null) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED, "invalid refresh token");
        }
        AuthSessionEntity session = authSessionMapper.selectBySessionId(sessionId);
        if (session == null || session.getRevokedAt() != null || session.getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED, "refresh token expired");
        }
        String redisHash = String.valueOf(redisTemplate.opsForValue().get(refreshKey(sessionId)));
        String hash = RefreshTokenCodec.hash(rawToken);
        if (!hash.equals(session.getRefreshTokenHash()) || !hash.equals(redisHash)) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED, "refresh token invalid");
        }
        UserEntity user = userMapper.selectByIdActive(session.getUserId());
        if (user == null || user.getStatus() != UserStatus.ENABLED) {
            throw new BusinessException(ErrorCode.UNAUTHENTICATED, "invalid user");
        }
        return new AuthTokenVo(
                jwtTokenService.createAccessToken(user.getId(), user.getUsername(), sessionId),
                request.refreshToken(),
                properties.accessTokenTtl().toSeconds(),
                user.getId(),
                user.getUsername(),
                user.getRealName()
        );
    }

    @Transactional
    public void logout(String sessionId) {
        AuthSessionEntity session = authSessionMapper.selectBySessionId(sessionId);
        if (session != null && session.getRevokedAt() == null) {
            session.setRevokedAt(LocalDateTime.now());
            authSessionMapper.updateById(session);
        }
        redisTemplate.delete(refreshKey(sessionId));
    }

    public CurrentUserVo me(CurrentUser currentUser) {
        DepartmentEntity department = departmentMapper.selectById(currentUser.departmentId());
        return new CurrentUserVo(
                currentUser.id(),
                currentUser.username(),
                currentUser.realName(),
                currentUser.departmentId(),
                department == null ? null : department.getDeptName(),
                currentUser.dataScope(),
                currentUser.permissions(),
                currentUser.roles()
        );
    }

    public UserPrincipal principal(UserEntity user) {
        CurrentUser currentUser = new CurrentUser(
                user.getId(),
                user.getUsername(),
                user.getRealName(),
                user.getDepartmentId(),
                null,
                null,
                permissionCacheService.dataScope(user.getId()),
                new HashSet<>(permissionCacheService.permissions(user.getId())),
                new HashSet<>(userMapper.selectRoleCodes(user.getId()))
        );
        return new UserPrincipal(currentUser, currentUser.permissions().stream()
                .map(permission -> (org.springframework.security.core.GrantedAuthority)
                        () -> permission)
                .toList());
    }

    private String refreshKey(String sessionId) {
        return "eh:auth:refresh:" + sessionId;
    }

    private long loginFailures(String username) {
        Object value = redisTemplate.opsForValue().get(loginFailureKey(username));
        return value instanceof Number number ? number.longValue() : 0L;
    }

    private BusinessException invalidCredentials(String username) {
        String key = loginFailureKey(username);
        Long attempts = redisTemplate.opsForValue().increment(key);
        if (attempts != null && attempts == 1L) {
            redisTemplate.expire(key, LOGIN_FAILURE_TTL);
        }
        operationalMetrics.login("invalid_credentials");
        return new BusinessException(ErrorCode.UNAUTHENTICATED, "invalid username or password");
    }

    private String loginFailureKey(String username) {
        return "eh:auth:login-fail:" + username;
    }
}
