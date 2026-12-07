package com.sumpositive.project.dto.request;

import com.sumpositive.common.enums.TicketPriority;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateProjectRequest {

    @NotBlank(message = "Project name is required")
    @Size(min = 2, max = 120, message = "Project name must be between 2 and 120 characters")
    private String name;

    @NotBlank(message = "Project key is required")
    @Pattern(
            regexp = "^[A-Z][A-Z0-9]{1,9}$",
            message = "Project key must be 2 to 10 uppercase alphanumeric characters starting with a letter"
    )
    private String projectKey;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    private UUID departmentId;

    private UUID templateId;

    @NotNull(message = "Project lead user ID is required")
    private UUID leadUserId;

    @Builder.Default
    private TicketPriority defaultPriority = TicketPriority.MEDIUM;

    private LocalDate startDate;

    private LocalDate targetEndDate;

    @Valid
    private List<AddProjectMemberRequest> initialMembers;
}