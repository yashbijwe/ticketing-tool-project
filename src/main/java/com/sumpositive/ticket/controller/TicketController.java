package com.sumpositive.ticket.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.ticket.dto.request.AssignTicketRequest;
import com.sumpositive.ticket.dto.request.ChangeTicketStatusRequest;
import com.sumpositive.ticket.dto.request.CreateTicketRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketRequest;
import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.ticket.dto.response.TicketSummaryResponse;
import com.sumpositive.ticket.service.TicketService;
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
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/tickets")
@RequiredArgsConstructor
@Tag(name = "Tickets", description = "Ticket creation, workflow transitions, assignments, and backlog search")
public class TicketController {

    private final TicketService ticketService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Search and filter tickets across accessible projects or within a specific project")
    public ResponseEntity<ApiResponse<PagedResponse<TicketSummaryResponse>>> getTickets(
            @RequestParam(required = false) UUID projectId,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) TicketStatus status,
            @RequestParam(required = false) TicketPriority priority,
            @RequestParam(required = false) TicketType type,
            @RequestParam(required = false) UUID assigneeId,
            @RequestParam(required = false) UUID reporterId,
            @RequestParam(required = false, defaultValue = "false") boolean assignedToMe,
            @RequestParam(required = false, defaultValue = "false") boolean reportedByMe,
            @PageableDefault(size = AppConstants.DEFAULT_PAGE_SIZE, sort = "updatedAt", direction = Sort.Direction.DESC)
            Pageable pageable) {
        PagedResponse<TicketSummaryResponse> tickets = ticketService.getTickets(
                projectId, search, status, priority, type, assigneeId, reporterId, assignedToMe, reportedByMe, pageable);
        return ResponseEntity.ok(ApiResponse.success(tickets));
    }

    @GetMapping("/{ticketId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get full ticket details including description, attachments, comments, and history")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> getTicketById(@PathVariable UUID ticketId) {
        TicketDetailResponse ticket = ticketService.getTicketById(ticketId);
        return ResponseEntity.ok(ApiResponse.success(ticket));
    }

    @GetMapping("/key/{ticketKey}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve ticket details by human-readable key (e.g., PROJ-101)")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> getTicketByKey(@PathVariable String ticketKey) {
        TicketDetailResponse ticket = ticketService.getTicketByKey(ticketKey);
        return ResponseEntity.ok(ApiResponse.success(ticket));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_CREATE + "')")
    @Operation(summary = "Create a new ticket in a project and generate the next sequential project ticket key")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> createTicket(
            @Valid @RequestBody CreateTicketRequest request) {
        TicketDetailResponse created = ticketService.createTicket(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Ticket created successfully", created));
    }

    @PutMapping("/{ticketId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_EDIT + "')")
    @Operation(summary = "Update ticket title, description, type, priority, due date, or labels")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> updateTicket(
            @PathVariable UUID ticketId,
            @Valid @RequestBody UpdateTicketRequest request) {
        TicketDetailResponse updated = ticketService.updateTicket(ticketId, request);
        return ResponseEntity.ok(ApiResponse.success("Ticket updated successfully", updated));
    }

    @PatchMapping("/{ticketId}/status")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_CHANGE_STATUS + "')")
    @Operation(summary = "Transition ticket workflow status (enforces valid state machine rules)")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> changeTicketStatus(
            @PathVariable UUID ticketId,
            @Valid @RequestBody ChangeTicketStatusRequest request) {
        TicketDetailResponse updated = ticketService.changeTicketStatus(ticketId, request);
        return ResponseEntity.ok(ApiResponse.success("Ticket status updated", updated));
    }

    @PatchMapping("/{ticketId}/assign")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_ASSIGN + "')")
    @Operation(summary = "Assign or unassign a ticket to an active project member")
    public ResponseEntity<ApiResponse<TicketDetailResponse>> assignTicket(
            @PathVariable UUID ticketId,
            @Valid @RequestBody AssignTicketRequest request) {
        TicketDetailResponse updated = ticketService.assignTicket(ticketId, request);
        return ResponseEntity.ok(ApiResponse.success("Ticket assignee updated", updated));
    }

    @DeleteMapping("/{ticketId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_DELETE + "')")
    @Operation(summary = "Soft-delete or remove a ticket from the project")
    public ResponseEntity<ApiResponse<Void>> deleteTicket(@PathVariable UUID ticketId) {
        ticketService.deleteTicket(ticketId);
        return ResponseEntity.ok(ApiResponse.success("Ticket deleted successfully", null));
    }
}