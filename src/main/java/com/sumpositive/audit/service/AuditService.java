package com.sumpositive.audit.service;

import com.sumpositive.audit.dto.request.AuditSearchRequest;
import com.sumpositive.audit.dto.response.AuditLogResponse;
import com.sumpositive.common.response.PagedResponse;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Map;
import java.util.UUID;

public interface AuditService {

    PagedResponse<AuditLogResponse> getOrganizationAuditLogs(AuditSearchRequest filter, Pageable pageable);

    AuditLogResponse getAuditLogById(UUID auditLogId);

    List<AuditLogResponse> getEntityAuditHistory(String entityType, UUID entityId);

    void recordEvent(
            UUID organizationId,
            String entityType,
            UUID entityId,
            String entityKey,
            String action,
            String summary,
            Map<String, Object> oldValues,
            Map<String, Object> newValues);
}