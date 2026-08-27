package com.enterprisehub.security.user.controller;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.security.user.dto.RoleCreateRequest;
import com.enterprisehub.security.user.dto.RolePermissionRequest;
import com.enterprisehub.security.user.service.RoleApplicationService;
import com.enterprisehub.security.user.vo.PermissionVo;
import com.enterprisehub.security.user.vo.RoleVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Profile("!local")
public class RoleController {

    private final RoleApplicationService roleService;

    public RoleController(RoleApplicationService roleService) {
        this.roleService = roleService;
    }

    @GetMapping("/api/v1/roles")
    @PreAuthorize("hasAuthority('role:read')")
    public ApiResponse<List<RoleVo>> roles(HttpServletRequest request) {
        return ApiResponseBuilder.success(roleService.roles(), request);
    }

    @PostMapping("/api/v1/roles")
    @PreAuthorize("hasAuthority('role:create')")
    public ApiResponse<RoleVo> create(
            @Valid @RequestBody RoleCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(roleService.create(body), request);
    }

    @PutMapping("/api/v1/roles/{id}/permissions")
    @PreAuthorize("hasAuthority('role:update')")
    public ApiResponse<Void> permissions(
            @PathVariable Long id,
            @Valid @RequestBody RolePermissionRequest body,
            HttpServletRequest request
    ) {
        roleService.setRolePermissions(id, body);
        return ApiResponseBuilder.success(null, request);
    }

    @GetMapping("/api/v1/permissions")
    @PreAuthorize("hasAuthority('permission:read')")
    public ApiResponse<List<PermissionVo>> permissions(HttpServletRequest request) {
        return ApiResponseBuilder.success(roleService.permissions(), request);
    }
}
