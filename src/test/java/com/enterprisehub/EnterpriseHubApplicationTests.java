package com.enterprisehub;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.exception.ErrorCode;
import com.enterprisehub.security.jwt.JwtTokenService;
import com.enterprisehub.security.jwt.RefreshTokenCodec;
import com.enterprisehub.security.user.domain.DataScope;
import io.jsonwebtoken.Claims;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class EnterpriseHubApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Test
    void contextLoads() {
    }

    @Test
    void apiResponseUsesSpecifiedSuccessAndErrorCodes() {
        ApiResponse<String> success = ApiResponse.success("ok", "trace-123");
        ApiResponse<Void> failure = ApiResponse.failure(
                ErrorCode.BUSINESS_CONFLICT,
                "conflict",
                "trace-123"
        );

        assertThat(success.code()).isEqualTo("0");
        assertThat(success.message()).isEqualTo("success");
        assertThat(failure.code()).isEqualTo("BUSINESS_CONFLICT");
    }

    @Test
    void protectedEndpointsReturnUnified401WithoutAuthentication() throws Exception {
        mockMvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("UNAUTHENTICATED"));
    }

    @Test
    void jwtCarriesUserAndSessionClaims() {
        String token = jwtTokenService.createAccessToken(42L, "admin", "session-123");
        Claims claims = jwtTokenService.parseClaims(token);

        assertThat(claims.getSubject()).isEqualTo("admin");
        assertThat(claims.get("uid", Number.class).longValue()).isEqualTo(42L);
        assertThat(claims.get("sid", String.class)).isEqualTo("session-123");
    }

    @Test
    void refreshTokenHashAndDataScopeRulesMatchSpecification() {
        String refreshToken = RefreshTokenCodec.issue("session-123");
        String rawToken = RefreshTokenCodec.rawToken(refreshToken);

        assertThat(RefreshTokenCodec.sessionId(refreshToken)).isEqualTo("session-123");
        assertThat(RefreshTokenCodec.hash(rawToken)).hasSize(64);
        assertThat(DataScope.max(DataScope.SELF, DataScope.DEPARTMENT)).isEqualTo(DataScope.DEPARTMENT);
        assertThat(DataScope.max(DataScope.DEPARTMENT, DataScope.ALL)).isEqualTo(DataScope.ALL);
    }
}
