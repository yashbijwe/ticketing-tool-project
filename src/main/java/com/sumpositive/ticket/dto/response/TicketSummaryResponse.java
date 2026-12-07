package com.sumpositive.ticket.dto.response;

import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketSummaryResponse {

    private UUID id;
    private String ticketKey;
    private UUID projectId;
    private String projectKey;
    private String projectName;
    private TicketType type;
    private String title;
    private TicketStatus status;
    private TicketPriority priority;
    private UserBriefDto assignee;
    private UserBriefDto reporter;
    private Integer storyPoints;
    private LocalDate dueDate;
    private Set<String> labels;
    private long commentsCount;
    private long attachmentsCount;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class UserBriefDto {
        private UUID id;
        private String fullName;
        private String email;
    }
}