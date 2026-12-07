package com.sumpositive.audit.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuditSearchRequest {

    private String search;

    private String entityType;

    private UUID entityId;

    private String entityKey;

    private String action;

    private UUID actorUserId;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant fromTimestamp;

    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
    private Instant toTimestamp;
}