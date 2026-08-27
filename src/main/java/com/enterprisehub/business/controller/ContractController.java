package com.enterprisehub.business.controller;

import com.enterprisehub.business.domain.ContractStatus;
import com.enterprisehub.business.dto.ContractCreateRequest;
import com.enterprisehub.business.dto.ContractStatusRequest;
import com.enterprisehub.business.dto.ContractUpdateRequest;
import com.enterprisehub.business.service.ContractApplicationService;
import com.enterprisehub.business.vo.ContractVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/contracts")
@Profile("!local")
@Validated
public class ContractController {

    private final ContractApplicationService contractService;

    public ContractController(ContractApplicationService contractService) {
        this.contractService = contractService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('contract:read')")
    public ApiResponse<PageResponse<ContractVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) ContractStatus status,
            @RequestParam(required = false) String contractType,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                contractService.page(page, size, status, contractType, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('contract:create')")
    public ApiResponse<ContractVo> create(
            @Valid @RequestBody ContractCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(contractService.create(body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('contract:read')")
    public ApiResponse<ContractVo> get(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(contractService.get(id, CurrentUserResolver.currentUser()), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('contract:update')")
    public ApiResponse<ContractVo> update(
            @PathVariable Long id,
            @Valid @RequestBody ContractUpdateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(contractService.update(id, body, CurrentUserResolver.currentUser()), request);
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasAuthority('contract:update')")
    public ApiResponse<ContractVo> status(
            @PathVariable Long id,
            @Valid @RequestBody ContractStatusRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(contractService.changeStatus(id, body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/expiring")
    @PreAuthorize("hasAuthority('contract:read')")
    public ApiResponse<List<ContractVo>> expiring(HttpServletRequest request) {
        return ApiResponseBuilder.success(contractService.expiring(CurrentUserResolver.currentUser()), request);
    }
}
