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
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TicketDetailResponse {

    private UUID id;
    private String ticketKey;
    private UUID projectId;
    private String projectKey;
    private String projectName;
    private TicketType type;
    private String title;
    private String description;
    private TicketStatus status;
    private TicketPriority priority;
    private TicketSummaryResponse.UserBriefDto assignee;
    private TicketSummaryResponse.UserBriefDto reporter;
    private ParentTicketBriefDto parentTicket;
    private Integer storyPoints;
    private LocalDate dueDate;
    private Set<String> labels;
    private boolean watchedByCurrentUser;
    private long watchersCount;
    private List<CommentDto> comments;
    private List<AttachmentDto> attachments;
    private List<ActivityDto> activities;
    private Instant resolvedAt;
    private Instant closedAt;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ParentTicketBriefDto {
        private UUID id;
        private String ticketKey;
        private String title;
        private TicketStatus status;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class CommentDto {
        private UUID id;
        private UUID authorId;
        private String authorFullName;
        private String authorEmail;
        private String body;
        private boolean internalNote;
        private boolean edited;
        private Instant createdAt;
        private Instant updatedAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class AttachmentDto {
        private UUID id;
        private String fileName;
        private String contentType;
        private long fileSizeBytes;
        private String storageUrl;
        private UUID uploadedById;
        private String uploadedByFullName;
        private Instant createdAt;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ActivityDto {
        private UUID id;
        private UUID actorId;
        private String actorFullName;
        private String actionType;
        private String fieldName;
        private String oldValue;
        private String newValue;
        private Instant createdAt;
    }
}