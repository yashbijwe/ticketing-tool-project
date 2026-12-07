package com.sumpositive.itsupport.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportQueueMetricsResponse {

    private long totalRequests;
    private long openRequests;
    private long inProgressRequests;
    private long waitingOnUserRequests;
    private long resolvedRequests;
    private long closedRequests;
    private long unassignedRequests;
    private long slaBreachedRequests;
    private long resolvedTodayCount;
    private Double averageResolutionHours;
    private Map<String, Long> requestsByCategory;
}