package com.sumpositive.platform.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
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
public class UpdatePlatformDefaultsRequest {

    @NotBlank(message = "Default ticket prefix is required")
    @Pattern(regexp = "^[A-Z]{2,5}$", message = "Ticket prefix must be 2 to 5 uppercase letters")
    private String defaultTicketPrefix;

    @NotBlank(message = "Default support prefix is required")
    @Pattern(regexp = "^[A-Z]{2,5}$", message = "Support prefix must be 2 to 5 uppercase letters")
    private String defaultSupportPrefix;

    @Min(value = 1, message = "Max attachment size must be at least 1 MB")
    @Max(value = 100, message = "Max attachment size cannot exceed 100 MB")
    private int defaultMaxAttachmentMb;

    @Min(value = 1, message = "SLA response hours must be at least 1 hour")
    @Max(value = 168, message = "SLA response hours cannot exceed 168 hours")
    private int defaultSupportSlaHours;

    @NotBlank(message = "Default timezone is required")
    @Size(max = 60, message = "Timezone cannot exceed 60 characters")
    private String defaultTimezone;
}