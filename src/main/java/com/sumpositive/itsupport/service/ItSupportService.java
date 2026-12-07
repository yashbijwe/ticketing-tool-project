package com.sumpositive.itsupport.service;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.itsupport.dto.request.AddSupportCommentRequest;
import com.sumpositive.itsupport.dto.request.AssignSupportAgentRequest;
import com.sumpositive.itsupport.dto.request.CreateSupportRequest;
import com.sumpositive.itsupport.dto.request.ResolveSupportRequest;
import com.sumpositive.itsupport.dto.request.UpdateSupportStatusRequest;
import com.sumpositive.itsupport.dto.response.SupportQueueMetricsResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestDetailResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestSummaryResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ItSupportService {

    SupportQueueMetricsResponse getQueueStats();

    PagedResponse<SupportRequestSummaryResponse> getSupportRequests(
            String search,
            SupportStatus status,
            TicketPriority priority,
            String category,
            UUID assignedAgentId,
            boolean unassignedOnly,
            boolean slaBreachedOnly,
            Pageable pageable);

    SupportRequestDetailResponse getSupportRequestById(UUID requestId);

    SupportRequestDetailResponse createSupportRequest(CreateSupportRequest request);

    SupportRequestDetailResponse assignSupportAgent(UUID requestId, AssignSupportAgentRequest request);

    SupportRequestDetailResponse updateSupportStatus(UUID requestId, UpdateSupportStatusRequest request);

    SupportRequestDetailResponse addComment(UUID requestId, AddSupportCommentRequest request);

    SupportRequestDetailResponse resolveSupportRequest(UUID requestId, ResolveSupportRequest request);

    SupportRequestDetailResponse closeSupportRequest(UUID requestId);

    SupportRequestDetailResponse escalateToProjectTicket(UUID requestId, UUID targetProjectId);
}