package com.sumpositive.itsupport.dto.response;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupportRequestDetailResponse {

    private UUID id;
    private UUID organizationId;
    private String requestNumber;
    private String subject;
    private String description;
    private String category;
    private SupportStatus status;
    private TicketPriority priority;
    private SupportRequestSummaryResponse.AgentBriefDto requester;
    private SupportRequestSummaryResponse.AgentBriefDto assignedAgent;
    private UUID affectedDepartmentId;
    private String affectedDepartmentName;
    private String assetTag;
    private Instant slaDueAt;
    private boolean slaBreached;
    private LinkedTicketBriefDto linkedTicket;
    private String resolutionNotes;
    private String rootCauseCategory;
    private List<SupportCommentDto> comments;
    private Instant firstRespondedAt;
    private Instant resolvedAt;
    private Instant closedAt;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class LinkedTicketBriefDto {
        private UUID id;
        private String ticketKey;
        private String title;
        private UUID projectId;
        private String projectKey;
        private String status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class SupportCommentDto {
        private UUID id;
        private UUID authorId;
        private String authorFullName;
        private String authorEmail;
        private String body;
        private boolean internalNote;
        private Instant createdAt;
        private Instant updatedAt;
    }
}