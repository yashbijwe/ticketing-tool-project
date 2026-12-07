package com.sumpositive.ticket.dto.request;

import com.sumpositive.common.enums.TicketStatus;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ChangeTicketStatusRequest {

    @NotNull(message = "Target ticket status is required")
    private TicketStatus status;

    @Size(max = 1000, message = "Transition comment cannot exceed 1000 characters")
    private String comment;
}