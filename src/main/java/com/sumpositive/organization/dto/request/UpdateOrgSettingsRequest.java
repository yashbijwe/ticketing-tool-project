package com.sumpositive.organization.dto.request;

import com.sumpositive.common.enums.TicketPriority;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateOrgSettingsRequest {

    @NotBlank(message = "Timezone is required")
    @Size(max = 60, message = "Timezone cannot exceed 60 characters")
    private String timezone;

    @NotBlank(message = "Date format is required")
    @Size(max = 30, message = "Date format cannot exceed 30 characters")
    private String dateFormat;

    @NotBlank(message = "Ticket ID prefix is required")
    @Pattern(regexp = "^[A-Z]{2,5}$", message = "Ticket ID prefix must be 2 to 5 uppercase letters")
    private String ticketPrefix;

    @NotBlank(message = "IT request prefix is required")
    @Pattern(regexp = "^[A-Z]{2,5}$", message = "IT request prefix must be 2 to 5 uppercase letters")
    private String supportPrefix;

    @NotNull(message = "Default ticket priority is required")
    private TicketPriority defaultPriority;

    @Min(value = 1, message = "Max attachment size must be at least 1 MB")
    @Max(value = 100, message = "Max attachment size cannot exceed 100 MB")
    private int maxAttachmentMb;

    private boolean reopenResolvedOnReply;

    private boolean m365SsoEnabled;

    private boolean notifyOnTicketAssigned;

    private boolean notifyOnStatusChanged;

    private boolean notifyOnCommentAndMention;

    private boolean dailySummaryEmailEnabled;
}