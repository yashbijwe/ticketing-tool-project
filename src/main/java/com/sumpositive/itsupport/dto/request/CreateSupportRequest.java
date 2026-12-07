package com.sumpositive.itsupport.dto.request;

import com.sumpositive.common.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateSupportRequest {

    @NotBlank(message = "Subject is required")
    @Size(min = 3, max = 250, message = "Subject must be between 3 and 250 characters")
    private String subject;

    @NotBlank(message = "Description is required")
    @Size(max = 20000, message = "Description cannot exceed 20000 characters")
    private String description;

    @NotBlank(message = "Support category is required")
    @Size(max = 60, message = "Category cannot exceed 60 characters")
    private String category;

    @Builder.Default
    private TicketPriority priority = TicketPriority.MEDIUM;

    private UUID affectedDepartmentId;

    private String assetTag;
}