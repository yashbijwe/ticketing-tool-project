package com.sumpositive.dashboard.service;

import com.sumpositive.dashboard.dto.request.DashboardFilterRequest;
import com.sumpositive.dashboard.dto.response.MyWorkDashboardResponse;
import com.sumpositive.dashboard.dto.response.ProjectOverviewStatsResponse;

import java.util.UUID;

public interface DashboardService {

    MyWorkDashboardResponse getMyWorkDashboard(DashboardFilterRequest filter);

    ProjectOverviewStatsResponse getProjectOverviewStats(UUID projectId, DashboardFilterRequest filter);
}