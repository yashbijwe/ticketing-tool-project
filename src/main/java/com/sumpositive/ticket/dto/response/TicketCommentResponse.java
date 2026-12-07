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
public class TicketCommentResponse {

    private UUID id;
    private UUID ticketId;
    private UUID authorId;
    private String authorFullName;
    private String authorEmail;
    private String body;
    private boolean internalNote;
    private boolean edited;
    private Instant createdAt;
    private Instant updatedAt;
}