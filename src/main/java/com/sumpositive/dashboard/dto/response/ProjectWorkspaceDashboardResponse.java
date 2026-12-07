package com.sumpositive.dashboard.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectWorkspaceDashboardResponse {
    private UUID projectId;
    private String projectKey;
    private String projectName;
    private ProjectStatus status;
    private long totalTickets;
    private long openTickets;
    private long overdueTickets;
    private Map<TicketStatus, Long> ticketsByStatus;
    private Map<TicketPriority, Long> ticketsByPriority;
    private List<MemberWorkloadDto> memberWorkloads;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class MemberWorkloadDto {
        private UUID userId;
        private String fullName;
        private ProjectRoleType role;
        private long openAssignedTickets;
    }
}