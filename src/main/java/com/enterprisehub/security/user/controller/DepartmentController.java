package com.enterprisehub.security.user.controller;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.security.user.dto.DepartmentCreateRequest;
import com.enterprisehub.security.user.dto.DepartmentUpdateRequest;
import com.enterprisehub.security.user.service.DepartmentApplicationService;
import com.enterprisehub.security.user.vo.DepartmentVo;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/departments")
@Profile("!local")
public class DepartmentController {

    private final DepartmentApplicationService departmentService;

    public DepartmentController(DepartmentApplicationService departmentService) {
        this.departmentService = departmentService;
    }

    @GetMapping("/tree")
    @PreAuthorize("hasAuthority('department:read')")
    public ApiResponse<List<DepartmentVo>> tree(HttpServletRequest request) {
        return ApiResponseBuilder.success(departmentService.tree(), request);
    }

    @PostMapping
    @PreAuthorize("hasAuthority('department:create')")
    public ApiResponse<DepartmentVo> create(
            @Valid @RequestBody DepartmentCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(departmentService.create(body), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('department:update')")
    public ApiResponse<DepartmentVo> update(
            @PathVariable Long id,
            @Valid @RequestBody DepartmentUpdateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(departmentService.update(id, body), request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAuthority('department:delete')")
    public ApiResponse<Void> delete(@PathVariable Long id, HttpServletRequest request) {
        departmentService.delete(id);
        return ApiResponseBuilder.success(null, request);
    }
}
