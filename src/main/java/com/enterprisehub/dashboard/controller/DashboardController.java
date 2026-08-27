package com.enterprisehub.dashboard.controller;

import com.enterprisehub.common.api.ApiResponse;
import com.enterprisehub.common.web.ApiResponseBuilder;
import com.enterprisehub.common.web.CurrentUserResolver;
import com.enterprisehub.dashboard.service.DashboardApplicationService;
import com.enterprisehub.dashboard.vo.DashboardApplicationVo;
import com.enterprisehub.dashboard.vo.DashboardDepartmentVo;
import com.enterprisehub.dashboard.vo.DashboardOverviewVo;
import com.enterprisehub.dashboard.vo.DashboardTrendVo;
import jakarta.servlet.http.HttpServletRequest;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/dashboard")
@Profile("!local")
@PreAuthorize("hasAuthority('report:read')")
public class DashboardController {

    private final DashboardApplicationService dashboardService;

    public DashboardController(DashboardApplicationService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/overview")
    public ApiResponse<DashboardOverviewVo> overview(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                dashboardService.overview(date, CurrentUserResolver.currentUser()),
                request
        );
    }

    @GetMapping("/trend")
    public ApiResponse<List<DashboardTrendVo>> trend(
            @RequestParam(required = false)
            @DateTimeFormat(pattern = "yyyy-MM") YearMonth month,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                dashboardService.trend(month, CurrentUserResolver.currentUser()),
                request
        );
    }

    @GetMapping("/departments")
    public ApiResponse<List<DashboardDepartmentVo>> departments(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startedDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endedDate,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                dashboardService.departments(startedDate, endedDate, CurrentUserResolver.currentUser()),
                request
        );
    }

    @GetMapping("/applications")
    public ApiResponse<List<DashboardApplicationVo>> applications(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startedDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endedDate,
            HttpServletRequest request
    ) {
        return ApiResponseBuilder.success(
                dashboardService.applications(startedDate, endedDate, CurrentUserResolver.currentUser()),
                request
        );
    }
}
