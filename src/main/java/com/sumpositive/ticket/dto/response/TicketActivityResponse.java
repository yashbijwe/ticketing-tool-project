package com.sumpositive.ticket.dto.response;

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
public class TicketActivityResponse {

    private UUID id;
    private UUID ticketId;
    private UUID actorId;
    private String actorFullName;
    private String actionType;
    private String fieldName;
    private String oldValue;
    private String newValue;
    private Instant createdAt;
}