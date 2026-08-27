package com.enterprisehub.business.controller;

import com.enterprisehub.business.domain.AssetStatus;
import com.enterprisehub.business.dto.AssetAssignRequest;
import com.enterprisehub.business.dto.AssetCreateRequest;
import com.enterprisehub.business.dto.AssetReturnRequest;
import com.enterprisehub.business.dto.AssetScrapRequest;
import com.enterprisehub.business.dto.AssetTransferRequest;
import com.enterprisehub.business.service.AssetApplicationService;
import com.enterprisehub.business.vo.AssetDetailVo;
import com.enterprisehub.business.vo.AssetVo;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/assets")
@Profile("!local")
@Validated
public class AssetController {

    private final AssetApplicationService assetService;

    public AssetController(AssetApplicationService assetService) {
        this.assetService = assetService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('asset:read')")
    public ApiResponse<PageResponse<AssetVo>> page(
            @RequestParam(defaultValue = "1") @Min(1) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) AssetStatus status,
            @RequestParam(required = false) String categoryCode,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                assetService.page(page, size, status, categoryCode, CurrentUserResolver.currentUser()),
                request
        );
    }

    @PostMapping
    @PreAuthorize("hasAuthority('asset:create')")
    public ApiResponse<AssetVo> create(
            @Valid @RequestBody AssetCreateRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(assetService.create(body, CurrentUserResolver.currentUser()), request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('asset:read')")
    public ApiResponse<AssetDetailVo> get(@PathVariable Long id, HttpServletRequest request) {
        return ApiResponseBuilder.success(assetService.get(id, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/assign")
    @PreAuthorize("hasAuthority('asset:assign')")
    public ApiResponse<AssetVo> assign(
            @PathVariable Long id,
            @Valid @RequestBody AssetAssignRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(assetService.assign(id, body, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/return")
    @PreAuthorize("hasAuthority('asset:assign')")
    public ApiResponse<AssetVo> returnAsset(
            @PathVariable Long id,
            @Valid @RequestBody AssetReturnRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(assetService.returnAsset(id, body, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/transfer")
    @PreAuthorize("hasAuthority('asset:transfer')")
    public ApiResponse<AssetVo> transfer(
            @PathVariable Long id,
            @Valid @RequestBody AssetTransferRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(assetService.transfer(id, body, CurrentUserResolver.currentUser()), request);
    }

    @PostMapping("/{id}/scrap")
    @PreAuthorize("hasAuthority('asset:scrap')")
    public ApiResponse<AssetVo> scrap(
            @PathVariable Long id,
            @Valid @RequestBody AssetScrapRequest body,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(assetService.scrap(id, body, CurrentUserResolver.currentUser()), request);
    }
}
