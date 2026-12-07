package com.sumpositive.dashboard.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.dashboard.dto.request.DashboardFilterRequest;
import com.sumpositive.dashboard.dto.response.MyWorkDashboardResponse;
import com.sumpositive.dashboard.dto.response.ProjectOverviewStatsResponse;
import com.sumpositive.dashboard.service.DashboardService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/dashboard")
@RequiredArgsConstructor
@Tag(name = "Dashboards & Analytics", description = "Role-scoped summary metrics, workload counters, and activity overviews")
public class DashboardController {

    private final DashboardService dashboardService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get personal work dashboard (assigned tickets, reported issues, upcoming deadlines, accessible projects)")
    public ResponseEntity<ApiResponse<MyWorkDashboardResponse>> getMyWorkDashboard(
            @ModelAttribute DashboardFilterRequest filter) {
        MyWorkDashboardResponse dashboard = dashboardService.getMyWorkDashboard(filter);
        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }

    @GetMapping("/projects/{projectId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get project workspace analytics (status distribution, priority breakdown, member workload, overdue count)")
    public ResponseEntity<ApiResponse<ProjectOverviewStatsResponse>> getProjectOverviewStats(
            @PathVariable UUID projectId,
            @ModelAttribute DashboardFilterRequest filter) {
        ProjectOverviewStatsResponse dashboard = dashboardService.getProjectOverviewStats(projectId, filter);
        return ResponseEntity.ok(ApiResponse.success(dashboard));
    }
}