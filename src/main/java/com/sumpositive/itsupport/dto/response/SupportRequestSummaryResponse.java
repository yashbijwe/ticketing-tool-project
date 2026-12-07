package com.sumpositive.itsupport.dto.response;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportRequestSummaryResponse {

    private UUID id;
    private String requestNumber;
    private String subject;
    private String category;
    private SupportStatus status;
    private TicketPriority priority;
    private AgentBriefDto requester;
    private AgentBriefDto assignedAgent;
    private UUID affectedDepartmentId;
    private String affectedDepartmentName;
    private Instant slaDueAt;
    private boolean slaBreached;
    private UUID linkedTicketId;
    private String linkedTicketKey;
    private long commentsCount;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AgentBriefDto {
        private UUID id;
        private String fullName;
        private String email;
    }
}