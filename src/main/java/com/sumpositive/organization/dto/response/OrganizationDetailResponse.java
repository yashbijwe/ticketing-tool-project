package com.sumpositive.organization.dto.response;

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
public class OrganizationDetailResponse {

    private UUID id;
    private String name;
    private String primaryDomain;
    private String description;
    private String logoUrl;
    private boolean active;
    private WorkspaceSettingsDto settings;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class WorkspaceSettingsDto {
        private String timezone;
        private String dateFormat;
        private String ticketPrefix;
        private String supportPrefix;
        private TicketPriority defaultPriority;
        private int maxAttachmentMb;
        private boolean reopenResolvedOnReply;
        private boolean m365SsoEnabled;
        private boolean notifyOnTicketAssigned;
        private boolean notifyOnStatusChanged;
        private boolean notifyOnCommentAndMention;
        private boolean dailySummaryEmailEnabled;
    }
}