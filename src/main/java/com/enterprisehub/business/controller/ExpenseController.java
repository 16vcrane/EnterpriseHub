package com.enterprisehub.business.controller;

import com.enterprisehub.business.domain.ExpenseFinanceStatus;
import com.enterprisehub.business.dto.ExpenseCreateRequest;
import com.enterprisehub.business.dto.ExpenseUpdateRequest;
import com.enterprisehub.business.service.ExpenseApplicationService;
import com.enterprisehub.business.vo.ExpenseDetailVo;
import com.enterprisehub.business.vo.ExpenseVo;
import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.api.PageResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.context.annotation.Profile;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/expenses")
@Profile("!local")
@Validated
public class ExpenseController {

    private final ExpenseApplicationService expenseService;

    public ExpenseController(ExpenseApplicationService expenseService) {
        this.expenseService = expenseService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('expense:read')")
    public ApiResponse<PageResponse<ExpenseVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) ExpenseFinanceStatus financeStatus,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                expenseService.page(page, size, financeStatus, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('expense:create')")
    public ApiResponse<ExpenseVo> create(
            @Valid @RequestBody ExpenseCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(expenseService.create(body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('expense:read')")
    public ApiResponse<ExpenseDetailVo> get(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(expenseService.get(id, CurrentUserResolver.currentUser()), request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('expense:update')")
    public ApiResponse<ExpenseVo> update(
            @PathVariable Long id,
            @Valid @RequestBody ExpenseUpdateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(expenseService.update(id, body, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/finance-process")
    @PreAuthorize("hasAuthority('expense:finance')")
    public ApiResponse<ExpenseVo> financeProcess(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(expenseService.financeProcess(id, CurrentUserResolver.currentUser()), request);
    }
}
