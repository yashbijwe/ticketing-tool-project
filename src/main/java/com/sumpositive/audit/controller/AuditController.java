package com.sumpositive.audit.controller;

import com.sumpositive.audit.dto.request.AuditSearchRequest;
import com.sumpositive.audit.dto.response.AuditLogResponse;
import com.sumpositive.audit.service.AuditService;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.common.response.PagedResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/audit-logs")
@RequiredArgsConstructor
@Tag(name = "Audit & Compliance Logs", description = "Immutable organization and entity activity audit trail")
public class AuditController {

    private final AuditService auditService;

    @GetMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_VIEW_AUDIT_LOG + "')")
    @Operation(summary = "Query organization audit logs with filtering by actor, entity, action, and date range")
    public ResponseEntity<ApiResponse<PagedResponse<AuditLogResponse>>> getAuditLogs(
            @ModelAttribute AuditSearchRequest filter,
            @PageableDefault(size = AppConstants.DEFAULT_PAGE_SIZE, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        PagedResponse<AuditLogResponse> logs = auditService.getOrganizationAuditLogs(filter, pageable);
        return ResponseEntity.ok(ApiResponse.success(logs));
    }

    @GetMapping("/{auditLogId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_VIEW_AUDIT_LOG + "')")
    @Operation(summary = "Retrieve detailed diff and metadata for a specific audit log entry")
    public ResponseEntity<ApiResponse<AuditLogResponse>> getAuditLogById(
            @PathVariable UUID auditLogId) {
        AuditLogResponse logEntry = auditService.getAuditLogById(auditLogId);
        return ResponseEntity.ok(ApiResponse.success(logEntry));
    }

    @GetMapping("/entities/{entityType}/{entityId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve chronological audit history for a specific domain entity (e.g., TICKET, PROJECT, USER)")
    public ResponseEntity<ApiResponse<List<AuditLogResponse>>> getEntityAuditHistory(
            @PathVariable String entityType,
            @PathVariable UUID entityId) {
        List<AuditLogResponse> history = auditService.getEntityAuditHistory(entityType, entityId);
        return ResponseEntity.ok(ApiResponse.success(history));
    }
}