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
public class TicketAttachmentResponse {

    private UUID id;
    private UUID ticketId;
    private String fileName;
    private String contentType;
    private long fileSizeBytes;
    private String storageUrl;
    private UUID uploadedById;
    private String uploadedByFullName;
    private Instant createdAt;
}