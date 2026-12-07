package com.sumpositive.itsupport.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.itsupport.dto.request.AssignSupportAgentRequest;
import com.sumpositive.itsupport.dto.request.CreateSupportRequest;
import com.sumpositive.itsupport.dto.request.ResolveSupportRequest;
import com.sumpositive.itsupport.dto.response.SupportQueueMetricsResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestDetailResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestSummaryResponse;
import com.sumpositive.itsupport.service.ItSupportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/it-support")
@RequiredArgsConstructor
@Tag(name = "IT Support Service Desk", description = "Internal organization IT helpdesk queue, triage, SLA tracking, and resolution")
public class ItSupportController {

    private final ItSupportService itSupportService;

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SUPPORT_WORK_QUEUE + "')")
    @Operation(summary = "Retrieve IT Support desk KPIs (open queue, unassigned, SLA breached, resolved today)")
    public ResponseEntity<ApiResponse<SupportQueueMetricsResponse>> getQueueMetrics() {
        SupportQueueMetricsResponse metrics = itSupportService.getQueueStats();
        return ResponseEntity.ok(ApiResponse.success(metrics));
    }

    @GetMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List IT support requests (agents see full org queue; standard members see their own requests)")
    public ResponseEntity<ApiResponse<PagedResponse<SupportRequestSummaryResponse>>> getSupportRequests(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) SupportStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) UUID assignedAgentId,
            @RequestParam(required = false, defaultValue = "false") boolean unassignedOnly,
            @RequestParam(required = false, defaultValue = "false") boolean slaBreachedOnly,
            @PageableDefault(size = AppConstants.DEFAULT_PAGE_SIZE, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        PagedResponse<SupportRequestSummaryResponse> requests = itSupportService.getSupportRequests(
                search, status, priority, category, assignedAgentId, unassignedOnly, slaBreachedOnly, pageable);
        return ResponseEntity.ok(ApiResponse.success(requests));
    }

    @GetMapping("/requests/{requestId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get full details of an IT support request including linked engineering ticket and SLA status")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> getSupportRequestById(
            @PathVariable UUID requestId) {
        SupportRequestDetailResponse response = itSupportService.getSupportRequestById(requestId);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PostMapping("/requests")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Submit a new internal IT support request")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> createSupportRequest(
            @Valid @RequestBody CreateSupportRequest request) {
        SupportRequestDetailResponse created = itSupportService.createSupportRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("IT support request submitted successfully", created));
    }

    @PatchMapping("/requests/{requestId}/assign")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SUPPORT_ASSIGN_AGENT + "')")
    @Operation(summary = "Assign or claim an IT support request to an IT Support Agent")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> assignSupportAgent(
            @PathVariable UUID requestId,
            @Valid @RequestBody AssignSupportAgentRequest request) {
        SupportRequestDetailResponse updated = itSupportService.assignSupportAgent(requestId, request);
        return ResponseEntity.ok(ApiResponse.success("Support request assigned", updated));
    }

    @PatchMapping("/requests/{requestId}/resolve")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SUPPORT_RESOLVE_CLOSE + "')")
    @Operation(summary = "Resolve an IT support request with resolution notes")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> resolveSupportRequest(
            @PathVariable UUID requestId,
            @Valid @RequestBody ResolveSupportRequest request) {
        SupportRequestDetailResponse resolved = itSupportService.resolveSupportRequest(requestId, request);
        return ResponseEntity.ok(ApiResponse.success("Support request resolved", resolved));
    }

    @PatchMapping("/requests/{requestId}/close")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Close a resolved IT support request")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> closeSupportRequest(
            @PathVariable UUID requestId) {
        SupportRequestDetailResponse closed = itSupportService.closeSupportRequest(requestId);
        return ResponseEntity.ok(ApiResponse.success("Support request closed", closed));
    }

    @PostMapping("/requests/{requestId}/escalate")
    @PreAuthorize("hasAuthority('" + PermissionCodes.SUPPORT_ESCALATE + "')")
    @Operation(summary = "Escalate an IT support request into a tracked engineering project ticket")
    public ResponseEntity<ApiResponse<SupportRequestDetailResponse>> escalateToProjectTicket(
            @PathVariable UUID requestId,
            @RequestParam UUID targetProjectId) {
        SupportRequestDetailResponse escalated = itSupportService.escalateToProjectTicket(requestId, targetProjectId);
        return ResponseEntity.ok(ApiResponse.success("Support request escalated to project ticket", escalated));
    }
}