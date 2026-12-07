package com.sumpositive.dashboard.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectOverviewStatsResponse {

    private UUID projectId;
    private String projectKey;
    private String projectName;
    private ProjectStatus status;
    private String departmentName;
    private String leadFullName;
    private LocalDate startDate;
    private LocalDate targetEndDate;

    private ProjectHealthMetricsDto metrics;
    private Map<TicketStatus, Long> ticketsByStatus;
    private Map<TicketPriority, Long> ticketsByPriority;
    private Map<TicketType, Long> ticketsByType;
    private List<MemberWorkloadDto> memberWorkloads;
    private List<RecentTicketDto> recentTickets;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectHealthMetricsDto {
        private long totalTickets;
        private long openTickets;
        private long inProgressTickets;
        private long resolvedTickets;
        private long closedTickets;
        private long reopenedTickets;
        private long unassignedTickets;
        private long overdueTickets;
        private double completionPercentage;
        private long totalStoryPoints;
        private long completedStoryPoints;
        private long activeMembersCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberWorkloadDto {
        private UUID userId;
        private String fullName;
        private String email;
        private ProjectRoleType projectRole;
        private long openTicketsCount;
        private long inProgressTicketsCount;
        private long resolvedTicketsCount;
        private long assignedStoryPoints;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentTicketDto {
        private UUID id;
        private String ticketKey;
        private String title;
        private TicketType type;
        private TicketStatus status;
        private TicketPriority priority;
        private String assigneeName;
        private Instant updatedAt;
    }
}