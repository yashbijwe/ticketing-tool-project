package com.sumpositive.ticket.service;

import com.sumpositive.ticket.dto.request.AddTicketCommentRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketCommentRequest;
import com.sumpositive.ticket.dto.response.TicketActivityResponse;
import com.sumpositive.ticket.dto.response.TicketAttachmentResponse;
import com.sumpositive.ticket.dto.response.TicketCommentResponse;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

public interface TicketCollaborationService {

    List<TicketCommentResponse> getComments(UUID ticketId);

    TicketCommentResponse addComment(UUID ticketId, AddTicketCommentRequest request);

    TicketCommentResponse updateComment(UUID ticketId, UUID commentId, UpdateTicketCommentRequest request);

    void deleteComment(UUID ticketId, UUID commentId);

    TicketAttachmentResponse uploadAttachment(UUID ticketId, MultipartFile file);

    void deleteAttachment(UUID ticketId, UUID attachmentId);

    void watchTicket(UUID ticketId);

    void unwatchTicket(UUID ticketId);

    List<TicketActivityResponse> getActivityStream(UUID ticketId);
}