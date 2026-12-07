package com.sumpositive.dashboard.dto.response;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OrgAdminDashboardResponse {
    private UUID organizationId;
    private String organizationName;
    private long totalMembers;
    private long activeMembers;
    private long totalProjects;
    private long activeProjects;
    private long totalTickets;
    private long overdueTickets;
    private Map<TicketStatus, Long> ticketsByStatus;
    private Map<TicketPriority, Long> ticketsByPriority;
    private Map<SupportStatus, Long> supportRequestsByStatus;
    private long slaBreachedSupportRequests;
}