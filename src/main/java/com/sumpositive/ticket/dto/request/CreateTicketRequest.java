package com.sumpositive.ticket.dto.request;

import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateTicketRequest {

    @NotNull(message = "Project ID is required")
    private UUID projectId;

    @NotNull(message = "Ticket type is required")
    private TicketType type;

    @NotBlank(message = "Ticket title is required")
    @Size(min = 3, max = 250, message = "Ticket title must be between 3 and 250 characters")
    private String title;

    @Size(max = 20000, message = "Description cannot exceed 20000 characters")
    private String description;

    // Optional; falls back to the project's defaultPriority if omitted
    private TicketPriority priority;

    private UUID assigneeUserId;

    private UUID parentTicketId;

    @PositiveOrZero(message = "Story points cannot be negative")
    private Integer storyPoints;

    private LocalDate dueDate;

    private Set<@NotBlank(message = "Label cannot be blank") @Size(max = 40) String> labels;
}