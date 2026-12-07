package com.sumpositive.dashboard.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformDashboardResponse {
    private long totalOrganizations;
    private long activeOrganizations;
    private long totalUsers;
    private long totalProjects;
    private long totalTickets;
    private long totalSupportRequests;
}