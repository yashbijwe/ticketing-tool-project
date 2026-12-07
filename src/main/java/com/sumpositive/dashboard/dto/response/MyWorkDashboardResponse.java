package com.sumpositive.dashboard.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.SupportStatus;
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
public class MyWorkDashboardResponse {

    private UUID userId;
    private String fullName;
    private UUID organizationId;
    private String organizationName;

    private PersonalKpisDto kpis;
    private Map<TicketStatus, Long> assignedTicketsByStatus;
    private Map<TicketPriority, Long> assignedTicketsByPriority;
    private List<AssignedTicketItemDto> focusTickets;
    private List<UpcomingDeadlineDto> upcomingDeadlines;
    private List<AccessibleProjectDto> myProjects;
    private List<MySupportRequestItemDto> openSupportRequests;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PersonalKpisDto {
        private long totalAssignedOpenTickets;
        private long inProgressTickets;
        private long criticalOrHighTickets;
        private long overdueTickets;
        private long dueNextSevenDays;
        private long reportedOpenTickets;
        private long activeProjectsCount;
        private long openItSupportRequests;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AssignedTicketItemDto {
        private UUID id;
        private String ticketKey;
        private UUID projectId;
        private String projectKey;
        private String projectName;
        private TicketType type;
        private String title;
        private TicketStatus status;
        private TicketPriority priority;
        private LocalDate dueDate;
        private boolean overdue;
        private Instant updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UpcomingDeadlineDto {
        private UUID ticketId;
        private String ticketKey;
        private String title;
        private String projectKey;
        private TicketPriority priority;
        private TicketStatus status;
        private LocalDate dueDate;
        private long daysRemaining;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AccessibleProjectDto {
        private UUID projectId;
        private String projectKey;
        private String name;
        private ProjectStatus status;
        private ProjectRoleType myRole;
        private long myOpenTicketsCount;
        private long totalOpenTicketsCount;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MySupportRequestItemDto {
        private UUID id;
        private String requestNumber;
        private String subject;
        private String category;
        private SupportStatus status;
        private TicketPriority priority;
        private Instant slaDueAt;
        private boolean slaBreached;
        private Instant createdAt;
    }
}