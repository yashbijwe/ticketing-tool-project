package com.sumpositive.ticket.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.ticket.dto.request.AddTicketCommentRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketCommentRequest;
import com.sumpositive.ticket.dto.response.TicketActivityResponse;
import com.sumpositive.ticket.dto.response.TicketAttachmentResponse;
import com.sumpositive.ticket.dto.response.TicketCommentResponse;
import com.sumpositive.ticket.service.TicketCollaborationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/tickets/{ticketId}")
@RequiredArgsConstructor
@Tag(name = "Ticket Collaboration", description = "Ticket comments, file attachments, watchers, and activity audit stream")
public class TicketCollaborationController {

    private final TicketCollaborationService collaborationService;

    @GetMapping("/comments")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List chronological comments on a ticket")
    public ResponseEntity<ApiResponse<List<TicketCommentResponse>>> getComments(@PathVariable UUID ticketId) {
        List<TicketCommentResponse> comments = collaborationService.getComments(ticketId);
        return ResponseEntity.ok(ApiResponse.success(comments));
    }

    @PostMapping("/comments")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_VIEW + "')")
    @Operation(summary = "Add a new comment (public or internal note) to a ticket")
    public ResponseEntity<ApiResponse<TicketCommentResponse>> addComment(
            @PathVariable UUID ticketId,
            @Valid @RequestBody AddTicketCommentRequest request) {
        TicketCommentResponse comment = collaborationService.addComment(ticketId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Comment added successfully", comment));
    }

    @PutMapping("/comments/{commentId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_VIEW + "')")
    @Operation(summary = "Edit an existing comment authored by the current user")
    public ResponseEntity<ApiResponse<TicketCommentResponse>> updateComment(
            @PathVariable UUID ticketId,
            @PathVariable UUID commentId,
            @Valid @RequestBody UpdateTicketCommentRequest request) {
        TicketCommentResponse updated = collaborationService.updateComment(ticketId, commentId, request);
        return ResponseEntity.ok(ApiResponse.success("Comment updated successfully", updated));
    }

    @DeleteMapping("/comments/{commentId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_VIEW + "')")
    @Operation(summary = "Delete a comment (author or project admin)")
    public ResponseEntity<ApiResponse<Void>> deleteComment(
            @PathVariable UUID ticketId,
            @PathVariable UUID commentId) {
        collaborationService.deleteComment(ticketId, commentId);
        return ResponseEntity.ok(ApiResponse.success("Comment deleted successfully", null));
    }

    @PostMapping(value = "/attachments", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_VIEW + "')")
    @Operation(summary = "Upload a file attachment to a ticket (validates org maxAttachmentMb limit)")
    public ResponseEntity<ApiResponse<TicketAttachmentResponse>> uploadAttachment(
            @PathVariable UUID ticketId,
            @RequestPart("file") MultipartFile file) {
        TicketAttachmentResponse attachment = collaborationService.uploadAttachment(ticketId, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Attachment uploaded successfully", attachment));
    }

    @DeleteMapping("/attachments/{attachmentId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.TICKET_EDIT + "')")
    @Operation(summary = "Remove a file attachment from a ticket")
    public ResponseEntity<ApiResponse<Void>> deleteAttachment(
            @PathVariable UUID ticketId,
            @PathVariable UUID attachmentId) {
        collaborationService.deleteAttachment(ticketId, attachmentId);
        return ResponseEntity.ok(ApiResponse.success("Attachment deleted successfully", null));
    }

    @PostMapping("/watch")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Subscribe the current user as a watcher on the ticket")
    public ResponseEntity<ApiResponse<Void>> watchTicket(@PathVariable UUID ticketId) {
        collaborationService.watchTicket(ticketId);
        return ResponseEntity.ok(ApiResponse.success("Now watching ticket", null));
    }

    @DeleteMapping("/watch")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Unsubscribe the current user from watching the ticket")
    public ResponseEntity<ApiResponse<Void>> unwatchTicket(@PathVariable UUID ticketId) {
        collaborationService.unwatchTicket(ticketId);
        return ResponseEntity.ok(ApiResponse.success("Stopped watching ticket", null));
    }

    @GetMapping("/activity")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Fetch chronological field-level audit history for a ticket")
    public ResponseEntity<ApiResponse<List<TicketActivityResponse>>> getActivityStream(@PathVariable UUID ticketId) {
        List<TicketActivityResponse> activities = collaborationService.getActivityStream(ticketId);
        return ResponseEntity.ok(ApiResponse.success(activities));
    }
}