package com.enterprisehub.security.user.controller;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import com.enterprisehub.security.user.dto.PasswordResetRequest;
import com.enterprisehub.security.user.dto.StatusRequest;
import com.enterprisehub.security.user.dto.UserCreateRequest;
import com.enterprisehub.security.user.dto.UserRolesRequest;
import com.enterprisehub.security.user.dto.UserUpdateRequest;
import com.enterprisehub.security.user.service.RoleApplicationService;
import com.enterprisehub.security.user.service.UserApplicationService;
import com.enterprisehub.security.user.vo.UserVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users")
@Profile("!local")
@Validated
public class UserController {

    private final UserApplicationService userService;
    private final RoleApplicationService roleService;

    public UserController(UserApplicationService userService, RoleApplicationService roleService) {
        this.userService = userService;
        this.roleService = roleService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('user:read')")
    public ApiResponse<PageResponse<UserVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) String keyword,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                userService.page(page, size, keyword, CurrentUserResolver.currentUser()),
                request
        );
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('user:read')")
    public ApiResponse<UserVo> get(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(userService.get(id, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('user:create')")
    public ApiResponse<UserVo> create(
            @Valid @RequestBody UserCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(userService.create(body), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('user:update')")
    public ApiResponse<UserVo> update(
            @PathVariable Long id,
            @Valid @RequestBody UserUpdateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                userService.update(id, body, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('user:update')")
    public ApiResponse<Void> status(
            @PathVariable Long id,
            @Valid @RequestBody StatusRequest body,
            HttpServletRequest request
    ) {
        userService.changeStatus(id, body.status());
        return ApiResponseBuilder.success(null, request);
    }

    @PostMapping("/{id}/reset-password")
    @PreAuthorize("hasAuthority('user:update')")
    public ApiResponse<Void> resetPassword(
            @PathVariable Long id,
            @Valid @RequestBody PasswordResetRequest body,
            HttpServletRequest request
    ) {
        userService.resetPassword(id, body.password());
        return ApiResponseBuilder.success(null, request);
    }

    @PutMapping("/{id}/roles")
    @PreAuthorize("hasAuthority('user:update')")
    public ApiResponse<Void> roles(
            @PathVariable Long id,
            @Valid @RequestBody UserRolesRequest body,
            HttpServletRequest request
    ) {
        roleService.setUserRoles(id, body);
        return ApiResponseBuilder.success(null, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('user:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        userService.delete(id, CurrentUserResolver.currentUser());
        return ApiResponseBuilder.success(null, request);
    }
}
