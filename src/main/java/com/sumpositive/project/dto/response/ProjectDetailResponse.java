package com.sumpositive.project.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectDetailResponse {

    private UUID id;
    private UUID organizationId;
    private String name;
    private String projectKey;
    private String description;
    private ProjectStatus status;
    private TicketPriority defaultPriority;
    private UUID departmentId;
    private String departmentName;
    private UUID templateId;
    private String templateName;
    private UUID leadUserId;
    private String leadFullName;
    private String leadEmail;
    private ProjectRoleType currentUserRole;
    private long ticketSequenceCounter;
    private TicketMetricsDto ticketMetrics;
    private List<ProjectMemberResponse> members;
    private LocalDate startDate;
    private LocalDate targetEndDate;
    private String createdBy;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TicketMetricsDto {
        private long totalTickets;
        private long openTickets;
        private long inProgressTickets;
        private long resolvedTickets;
        private long closedTickets;
    }
}