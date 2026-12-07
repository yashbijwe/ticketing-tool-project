package com.sumpositive.ticket.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignTicketRequest {

    // Nullable to allow unassigning a ticket back to the unassigned backlog
    private UUID assigneeUserId;
}