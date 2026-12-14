package com.sumpositive.ticket.mapper;

import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.ticket.dto.response.TicketSummaryResponse;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.entity.TicketAttachment;
import com.sumpositive.ticket.entity.TicketComment;
import com.sumpositive.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Component
public class TicketMapper {

    public TicketSummaryResponse toTicketSummaryResponse(
            Ticket ticket,
            long commentsCount,
            long attachmentsCount) {
        if (ticket == null) {
            return null;
        }

        Set<String> labelSet = ticket.getLabels() == null
                ? Collections.emptySet()
                : new LinkedHashSet<>(ticket.getLabels());

        return TicketSummaryResponse.builder()
                .id(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .projectId(ticket.getProject() != null ? ticket.getProject().getId() : null)
                .projectKey(ticket.getProject() != null ? ticket.getProject().getProjectKey() : null)
                .projectName(ticket.getProject() != null ? ticket.getProject().getName() : null)
                .type(ticket.getType())
                .title(ticket.getTitle())
                .status(ticket.getStatus())
                .priority(ticket.getPriority())
                .assignee(toUserBriefDto(ticket.getAssignee()))
                .reporter(toUserBriefDto(ticket.getReporter()))
                .storyPoints(ticket.getStoryPoints())
                .dueDate(ticket.getDueDate())
                .labels(labelSet)
                .commentsCount(commentsCount)
                .attachmentsCount(attachmentsCount)
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }

    public TicketDetailResponse toTicketDetailResponse(
            Ticket ticket,
            boolean watchedByCurrentUser,
            long watchersCount,
            List<TicketDetailResponse.ActivityDto> activities) {
        if (ticket == null) {
            return null;
        }
        return toTicketDetailResponse(
                ticket,
                ticket.getComments(),
                ticket.getAttachments(),
                watchedByCurrentUser,
                watchersCount,
                activities);
    }

    public TicketDetailResponse toTicketDetailResponse(
            Ticket ticket,
            List<TicketComment> comments,
            List<TicketAttachment> attachments,
            boolean watchedByCurrentUser,
            long watchersCount,
            List<TicketDetailResponse.ActivityDto> activities) {
        if (ticket == null) {
            return null;
        }

        Set<String> labelSet = ticket.getLabels() == null
                ? Collections.emptySet()
                : new LinkedHashSet<>(ticket.getLabels());

        List<TicketDetailResponse.CommentDto> commentDtos = comments == null
                ? List.of()
                : comments.stream()
                        .map(this::toCommentDto)
                        .toList();

        List<TicketDetailResponse.AttachmentDto> attachmentDtos = attachments == null
                ? List.of()
                : attachments.stream()
                        .map(this::toAttachmentDto)
                        .toList();

        return TicketDetailResponse.builder()
                .id(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .projectId(ticket.getProject() != null ? ticket.getProject().getId() : null)
                .projectKey(ticket.getProject() != null ? ticket.getProject().getProjectKey() : null)
                .projectName(ticket.getProject() != null ? ticket.getProject().getName() : null)
                .type(ticket.getType())
                .title(ticket.getTitle())
                .description(ticket.getDescription())
                .status(ticket.getStatus())
                .priority(ticket.getPriority())
                .assignee(toUserBriefDto(ticket.getAssignee()))
                .reporter(toUserBriefDto(ticket.getReporter()))
                .parentTicket(toParentTicketBriefDto(ticket.getParentTicket()))
                .storyPoints(ticket.getStoryPoints())
                .dueDate(ticket.getDueDate())
                .labels(labelSet)
                .watchedByCurrentUser(watchedByCurrentUser)
                .watchersCount(watchersCount)
                .comments(commentDtos)
                .attachments(attachmentDtos)
                .activities(activities != null ? activities : List.of())
                .resolvedAt(ticket.getResolvedAt())
                .closedAt(ticket.getClosedAt())
                .createdAt(ticket.getCreatedAt())
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }

    public TicketSummaryResponse.UserBriefDto toUserBriefDto(User user) {
        if (user == null) {
            return null;
        }
        return TicketSummaryResponse.UserBriefDto.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .build();
    }

    public TicketDetailResponse.ParentTicketBriefDto toParentTicketBriefDto(Ticket parentTicket) {
        if (parentTicket == null) {
            return null;
        }
        return TicketDetailResponse.ParentTicketBriefDto.builder()
                .id(parentTicket.getId())
                .ticketKey(parentTicket.getTicketKey())
                .title(parentTicket.getTitle())
                .status(parentTicket.getStatus())
                .build();
    }

    public TicketDetailResponse.CommentDto toCommentDto(TicketComment comment) {
        if (comment == null) {
            return null;
        }
        User author = comment.getAuthor();
        return TicketDetailResponse.CommentDto.builder()
                .id(comment.getId())
                .authorId(author != null ? author.getId() : null)
                .authorFullName(author != null ? author.getFullName() : null)
                .authorEmail(author != null ? author.getEmail() : null)
                .body(comment.getBody())
                .internalNote(comment.isInternalNote())
                .edited(comment.isEdited())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    public TicketDetailResponse.AttachmentDto toAttachmentDto(TicketAttachment attachment) {
        if (attachment == null) {
            return null;
        }
        User uploader = attachment.getUploadedBy();
        return TicketDetailResponse.AttachmentDto.builder()
                .id(attachment.getId())
                .fileName(attachment.getFileName())
                .contentType(attachment.getContentType())
                .fileSizeBytes(attachment.getFileSizeBytes())
                .storageUrl(attachment.getStorageUrl())
                .uploadedById(uploader != null ? uploader.getId() : null)
                .uploadedByFullName(uploader != null ? uploader.getFullName() : null)
                .createdAt(attachment.getCreatedAt())
                .build();
    }
}