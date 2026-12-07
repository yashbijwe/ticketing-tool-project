package com.sumpositive.ticket.service;

import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.ticket.dto.request.AssignTicketRequest;
import com.sumpositive.ticket.dto.request.ChangeTicketStatusRequest;
import com.sumpositive.ticket.dto.request.CreateTicketRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketRequest;
import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.ticket.dto.response.TicketSummaryResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface TicketService {

    PagedResponse<TicketSummaryResponse> getTickets(
            UUID projectId,
            String search,
            TicketStatus status,
            TicketPriority priority,
            TicketType type,
            UUID assigneeId,
            UUID reporterId,
            boolean assignedToMe,
            boolean reportedByMe,
            Pageable pageable);

    TicketDetailResponse getTicketById(UUID ticketId);

    TicketDetailResponse getTicketByKey(String ticketKey);

    TicketDetailResponse createTicket(CreateTicketRequest request);

    TicketDetailResponse updateTicket(UUID ticketId, UpdateTicketRequest request);

    TicketDetailResponse changeTicketStatus(UUID ticketId, ChangeTicketStatusRequest request);

    TicketDetailResponse assignTicket(UUID ticketId, AssignTicketRequest request);

    void deleteTicket(UUID ticketId);
}