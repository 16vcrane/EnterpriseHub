package com.enterprisehub.security.auth;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import com.enterprisehub.security.jwt.JwtTokenService;
import com.enterprisehub.security.user.dto.LoginRequest;
import com.enterprisehub.security.user.dto.RefreshRequest;
import com.enterprisehub.security.user.vo.AuthTokenVo;
import com.enterprisehub.security.user.vo.CurrentUserVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.context.annotation.Profile;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
@Profile("!local")
public class AuthController {

    private final AuthService authService;
    private final JwtTokenService jwtTokenService;

    public AuthController(AuthService authService, JwtTokenService jwtTokenService) {
        this.authService = authService;
        this.jwtTokenService = jwtTokenService;
    }

    @PostMapping("/login")
    public ApiResponse<AuthTokenVo> login(
            @Valid @RequestBody LoginRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(authService.login(body, request.getRemoteAddr()), request);
    }

    @PostMapping("/refresh")
    public ApiResponse<AuthTokenVo> refresh(
            @Valid @RequestBody RefreshRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(authService.refresh(body), request);
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
            @RequestHeader(name = "Authorization", required = false) String authorization,
            HttpServletRequest request
    ) {
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                String sessionId = jwtTokenService.parseClaims(authorization.substring(7)).get("sid", String.class);
                authService.logout(sessionId);
            } catch (Exception ignored) {
                // Expired access tokens cannot be used to resolve a session.
            }
        }
        return ApiResponseBuilder.success(null, request);
    }

    @GetMapping("/me")
    public ApiResponse<CurrentUserVo> me(HttpServletRequest request) {
        return ApiResponseBuilder.success(authService.me(CurrentUserResolver.currentUser()), request);
    }
}
