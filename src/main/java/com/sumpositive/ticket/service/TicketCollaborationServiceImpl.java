package com.sumpositive.ticket.service;

import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.ticket.dto.request.AddTicketCommentRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketCommentRequest;
import com.sumpositive.ticket.dto.response.TicketActivityResponse;
import com.sumpositive.ticket.dto.response.TicketAttachmentResponse;
import com.sumpositive.ticket.dto.response.TicketCommentResponse;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.entity.TicketAttachment;
import com.sumpositive.ticket.entity.TicketComment;
import com.sumpositive.ticket.entity.TicketWatcher;
import com.sumpositive.ticket.repository.TicketAttachmentRepository;
import com.sumpositive.ticket.repository.TicketCommentRepository;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.ticket.repository.TicketWatcherRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketCollaborationServiceImpl implements TicketCollaborationService {

    private static final String ROLE_PROJECT_ADMIN = "PROJECT_ADMIN";
    private static final long BYTES_PER_MB = 1024L * 1024L;

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository ticketCommentRepository;
    private final TicketAttachmentRepository ticketAttachmentRepository;
    private final TicketWatcherRepository ticketWatcherRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final PermissionEvaluatorService permissionEvaluator;
    private final UserRepository userRepository;

    @Override
    public List<TicketCommentResponse> getComments(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        return ticketCommentRepository.findAllByTicketIdWithAuthor(ticket.getId())
                .stream()
                .map(this::toCommentResponse)
                .toList();
    }

    @Override
    @Transactional
    public TicketCommentResponse addComment(UUID ticketId, AddTicketCommentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        ensureProjectIsActive(ticket.getProject());

        User author = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        TicketComment comment = TicketComment.builder()
                .ticket(ticket)
                .author(author)
                .body(request.getBody().trim())
                .internalNote(request.isInternalNote())
                .build();

        TicketComment saved = ticketCommentRepository.save(comment);

        if (!ticketWatcherRepository.existsByTicketIdAndUserId(ticketId, currentUserId)) {
            ticketWatcherRepository.save(TicketWatcher.builder().ticket(ticket).user(author).build());
        }

        return toCommentResponse(saved);
    }

    @Override
    @Transactional
    public TicketCommentResponse updateComment(UUID ticketId, UUID commentId, UpdateTicketCommentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        ensureProjectIsActive(ticket.getProject());

        TicketComment comment = ticketCommentRepository.findByIdAndTicketId(commentId, ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("TicketComment", "id", commentId));

        if (!comment.getAuthor().getId().equals(currentUserId)) {
            throw new BusinessRuleException("TKT-006", "You can only edit your own comments");
        }

        comment.setBody(request.getBody().trim());
        comment.setEdited(true);

        TicketComment saved = ticketCommentRepository.save(comment);
        return toCommentResponse(saved);
    }

    @Override
    @Transactional
    public void deleteComment(UUID ticketId, UUID commentId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        ensureProjectIsActive(ticket.getProject());

        TicketComment comment = ticketCommentRepository.findByIdAndTicketId(commentId, ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("TicketComment", "id", commentId));

        boolean isAuthor = comment.getAuthor().getId().equals(currentUserId);
        boolean isOrgAdmin = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);
        boolean isProjectAdmin = projectMemberRepository.findByProjectIdAndUserId(ticket.getProject().getId(), currentUserId)
                .map(pm -> ROLE_PROJECT_ADMIN.equals(pm.getProjectRole()))
                .orElse(false);

        if (!isAuthor && !isOrgAdmin && !isProjectAdmin) {
            throw new BusinessRuleException("TKT-007", "Only the comment author or a Project Admin can delete this comment");
        }

        ticketCommentRepository.delete(comment);
    }

    @Override
    @Transactional
    public TicketAttachmentResponse uploadAttachment(UUID ticketId, MultipartFile file) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        if (file == null || file.isEmpty()) {
            throw new BusinessRuleException("TKT-008", "Uploaded file cannot be empty");
        }

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        ensureProjectIsActive(ticket.getProject());

        Organization org = ticket.getOrganization();
        int maxMb = (org.getSettings() != null && org.getSettings().getMaxAttachmentMb() > 0)
                ? org.getSettings().getMaxAttachmentMb()
                : AppConstants.DEFAULT_MAX_ATTACHMENT_MB;
        long maxBytes = maxMb * BYTES_PER_MB;

        if (file.getSize() > maxBytes) {
            throw new BusinessRuleException(
                    "TKT-009",
                    "File size exceeds organization attachment limit of " + maxMb + " MB");
        }

        User uploader = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        String originalFilename = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename().trim()
                : "attachment-" + UUID.randomUUID();
        String storageKey = String.format("orgs/%s/tickets/%s/%s-%s",
                orgId, ticketId, UUID.randomUUID(), originalFilename);
        String storageUrl = "/api/v1/files/" + storageKey;

        TicketAttachment attachment = TicketAttachment.builder()
                .ticket(ticket)
                .fileName(originalFilename)
                .contentType(StringUtils.hasText(file.getContentType())
                        ? file.getContentType()
                        : "application/octet-stream")
                .fileSizeBytes(file.getSize())
                .storageKey(storageKey)
                .storageUrl(storageUrl)
                .uploadedBy(uploader)
                .build();

        TicketAttachment saved = ticketAttachmentRepository.save(attachment);
        log.info("Uploaded attachment '{}' ({} bytes) to ticket {}", originalFilename, file.getSize(), ticket.getTicketKey());

        return toAttachmentResponse(saved);
    }

    @Override
    @Transactional
    public void deleteAttachment(UUID ticketId, UUID attachmentId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        ensureProjectIsActive(ticket.getProject());

        TicketAttachment attachment = ticketAttachmentRepository.findByIdAndTicketId(attachmentId, ticketId)
                .orElseThrow(() -> new ResourceNotFoundException("TicketAttachment", "id", attachmentId));

        ticketAttachmentRepository.delete(attachment);
    }

    @Override
    @Transactional
    public void watchTicket(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = findAccessibleTicket(ticketId, orgId, currentUserId);
        if (ticketWatcherRepository.existsByTicketIdAndUserId(ticketId, currentUserId)) {
            return;
        }

        User user = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        ticketWatcherRepository.save(TicketWatcher.builder().ticket(ticket).user(user).build());
    }

    @Override
    @Transactional
    public void unwatchTicket(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        findAccessibleTicket(ticketId, orgId, currentUserId);
        ticketWatcherRepository.deleteByTicketIdAndUserId(ticketId, currentUserId);
    }

    @Override
    public List<TicketActivityResponse> getActivityStream(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        findAccessibleTicket(ticketId, orgId, currentUserId);
        // Wired to AuditLogRepository once the audit module is connected
        return List.of();
    }

    private Ticket findAccessibleTicket(UUID ticketId, UUID orgId, UUID userId) {
        Ticket ticket = ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        if (!permissionEvaluator.hasAssignedProjectPermission(
                userId, ticket.getProject().getId(), PermissionCodes.TICKET_VIEW)) {
            throw new AccessDeniedException("You do not have TICKET_VIEW permission for this project");
        }
        return ticket;
    }

    private void ensureProjectIsActive(Project project) {
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("TKT-001", "Cannot collaborate on tickets in an archived project");
        }
    }

    private TicketCommentResponse toCommentResponse(TicketComment comment) {
        return TicketCommentResponse.builder()
                .id(comment.getId())
                .ticketId(comment.getTicket().getId())
                .authorId(comment.getAuthor().getId())
                .authorFullName(comment.getAuthor().getFullName())
                .authorEmail(comment.getAuthor().getEmail())
                .body(comment.getBody())
                .internalNote(comment.isInternalNote())
                .edited(comment.isEdited())
                .createdAt(comment.getCreatedAt())
                .updatedAt(comment.getUpdatedAt())
                .build();
    }

    private TicketAttachmentResponse toAttachmentResponse(TicketAttachment attachment) {
        return TicketAttachmentResponse.builder()
                .id(attachment.getId())
                .ticketId(attachment.getTicket().getId())
                .fileName(attachment.getFileName())
                .contentType(attachment.getContentType())
                .fileSizeBytes(attachment.getFileSizeBytes())
                .storageUrl(attachment.getStorageUrl())
                .uploadedById(attachment.getUploadedBy().getId())
                .uploadedByFullName(attachment.getUploadedBy().getFullName())
                .createdAt(attachment.getCreatedAt())
                .build();
    }
}