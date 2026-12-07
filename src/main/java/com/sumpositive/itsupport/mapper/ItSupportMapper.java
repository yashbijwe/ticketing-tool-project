package com.sumpositive.itsupport.mapper;

import com.sumpositive.itsupport.dto.response.SupportRequestDetailResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestSummaryResponse;
import com.sumpositive.itsupport.entity.SupportComment;
import com.sumpositive.itsupport.entity.SupportRequest;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ItSupportMapper {

    public SupportRequestSummaryResponse toSummaryResponse(SupportRequest request, long commentsCount) {
        if (request == null) {
            return null;
        }

        Ticket linkedTicket = request.getLinkedTicket();

        return SupportRequestSummaryResponse.builder()
                .id(request.getId())
                .requestNumber(request.getRequestNumber())
                .subject(request.getSubject())
                .category(request.getCategory())
                .status(request.getStatus())
                .priority(request.getPriority())
                .requester(toAgentBriefDto(request.getRequester()))
                .assignedAgent(toAgentBriefDto(request.getAssignedAgent()))
                .affectedDepartmentId(request.getAffectedDepartment() != null
                        ? request.getAffectedDepartment().getId()
                        : null)
                .affectedDepartmentName(request.getAffectedDepartment() != null
                        ? request.getAffectedDepartment().getName()
                        : null)
                .slaDueAt(request.getSlaDueAt())
                .slaBreached(request.isSlaBreached())
                .linkedTicketId(linkedTicket != null ? linkedTicket.getId() : null)
                .linkedTicketKey(linkedTicket != null ? linkedTicket.getTicketKey() : null)
                .commentsCount(commentsCount)
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }

    public SupportRequestDetailResponse toDetailResponse(SupportRequest request, boolean includeInternalNotes) {
        if (request == null) {
            return null;
        }

        List<SupportRequestDetailResponse.SupportCommentDto> commentDtos = request.getComments() == null
                ? List.of()
                : request.getComments().stream()
                        .filter(comment -> includeInternalNotes || !comment.isInternalNote())
                        .map(this::toCommentDto)
                        .toList();

        return SupportRequestDetailResponse.builder()
                .id(request.getId())
                .organizationId(request.getOrganization() != null ? request.getOrganization().getId() : null)
                .requestNumber(request.getRequestNumber())
                .subject(request.getSubject())
                .description(request.getDescription())
                .category(request.getCategory())
                .status(request.getStatus())
                .priority(request.getPriority())
                .requester(toAgentBriefDto(request.getRequester()))
                .assignedAgent(toAgentBriefDto(request.getAssignedAgent()))
                .affectedDepartmentId(request.getAffectedDepartment() != null
                        ? request.getAffectedDepartment().getId()
                        : null)
                .affectedDepartmentName(request.getAffectedDepartment() != null
                        ? request.getAffectedDepartment().getName()
                        : null)
                .assetTag(request.getAssetTag())
                .slaDueAt(request.getSlaDueAt())
                .slaBreached(request.isSlaBreached())
                .linkedTicket(toLinkedTicketBriefDto(request.getLinkedTicket()))
                .resolutionNotes(request.getResolutionNotes())
                .rootCauseCategory(request.getRootCauseCategory())
                .comments(commentDtos)
                .firstRespondedAt(request.getFirstRespondedAt())
                .resolvedAt(request.getResolvedAt())
                .closedAt(request.getClosedAt())
                .createdAt(request.getCreatedAt())
                .updatedAt(request.getUpdatedAt())
                .build();
    }

    public SupportRequestSummaryResponse.AgentBriefDto toAgentBriefDto(User user) {
        if (user == null) {
            return null;
        }
        return SupportRequestSummaryResponse.AgentBriefDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .build();
    }

    public SupportRequestDetailResponse.LinkedTicketBriefDto toLinkedTicketBriefDto(Ticket ticket) {
        if (ticket == null) {
            return null;
        }
        return SupportRequestDetailResponse.LinkedTicketBriefDto.builder()
                .id(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .title(ticket.getTitle())
                .projectId(ticket.getProject() != null ? ticket.getProject().getId() : null)
                .projectKey(ticket.getProject() != null ? ticket.getProject().getProjectKey() : null)
                .status(ticket.getStatus() != null ? ticket.getStatus().name() : null)
                .build();
    }

    public SupportRequestDetailResponse.SupportCommentDto toCommentDto(SupportComment comment) {
        if (comment == null) {
            return null;
        }
        User author = comment.getAuthor();
        return SupportRequestDetailResponse.SupportCommentDto.builder()
                .id(comment.getId())
                .authorId(author != null ? author.getId() : null)
                .authorFullName(author != null ? author.getFullName() : null)
                .authorEmail(author != null ? author.getEmail() : null)
                .body(comment.getBody())
                .internalNote(comment.isInternalNote())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }
}