package com.sumpositive.project.dto.request;

import com.sumpositive.common.enums.TicketPriority;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProjectRequest {

    @NotBlank(message = "Project name is required")
    @Size(min = 2, max = 120, message = "Project name must be between 2 and 120 characters")
    private String name;

    @Size(max = 1000, message = "Description cannot exceed 1000 characters")
    private String description;

    private UUID departmentId;

    @NotNull(message = "Project lead user ID is required")
    private UUID leadUserId;

    @NotNull(message = "Default ticket priority is required")
    private TicketPriority defaultPriority;

    private LocalDate startDate;

    private LocalDate targetEndDate;
}