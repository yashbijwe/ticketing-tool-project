package com.sumpositive.audit.service;

import com.sumpositive.audit.dto.request.AuditSearchRequest;
import com.sumpositive.audit.dto.response.AuditLogResponse;
import com.sumpositive.audit.entity.AuditLog;
import com.sumpositive.audit.mapper.AuditMapper;
import com.sumpositive.audit.repository.AuditLogRepository;
import com.sumpositive.audit.specification.AuditLogSpecification;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.itsupport.entity.SupportRequest;
import com.sumpositive.itsupport.repository.SupportRequestRepository;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuditServiceImpl implements AuditService {

    private final AuditLogRepository auditLogRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final TicketRepository ticketRepository;
    private final SupportRequestRepository supportRequestRepository;
    private final AuditMapper auditMapper;

    @Override
    public PagedResponse<AuditLogResponse> getOrganizationAuditLogs(AuditSearchRequest filter, Pageable pageable) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        Page<AuditLog> page = auditLogRepository.findAll(
                AuditLogSpecification.filterBy(orgId, filter),
                pageable);

        return PagedResponse.from(page, auditMapper::toResponse);
    }
    @Override
    public AuditLogResponse getAuditLogById(UUID auditLogId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        AuditLog auditLog = auditLogRepository.findByIdAndOrganizationIdWithActor(auditLogId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("AuditLog", "id", auditLogId));

        return auditMapper.toResponse(auditLog);
    }

    @Override
    public List<AuditLogResponse> getEntityAuditHistory(String entityType, UUID entityId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        String normalizedType = entityType.trim().toUpperCase(Locale.ROOT);

        verifyEntityHistoryAccess(normalizedType, entityId, orgId, currentUserId);

        return auditLogRepository.findEntityHistoryWithActor(orgId, normalizedType, entityId)
                .stream()
                .map(auditMapper::toResponse)
                .toList();
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordEvent(
            UUID organizationId,
            String entityType,
            UUID entityId,
            String entityKey,
            String action,
            String summary,
            Map<String, Object> oldValues,
            Map<String, Object> newValues) {
        if (organizationId == null || entityId == null || !StringUtils.hasText(entityType) || !StringUtils.hasText(action)) {
            log.warn("Skipped malformed audit log event: orgId={}, entityType={}, entityId={}, action={}",
                    organizationId, entityType, entityId, action);
            return;
        }

        Organization organization = organizationRepository.getReferenceById(organizationId);
        User actor = resolveCurrentActorReference();

        ClientRequestMetadata metadata = extractRequestMetadata();

        AuditLog entry = AuditLog.builder()
                .organization(organization)
                .entityType(entityType.trim().toUpperCase(Locale.ROOT))
                .entityId(entityId)
                .entityKey(StringUtils.hasText(entityKey) ? entityKey.trim() : null)
                .action(action.trim().toUpperCase(Locale.ROOT))
                .summary(StringUtils.hasText(summary) ? summary.trim() : action.trim())
                .actor(actor)
                .ipAddress(metadata.ipAddress())
                .userAgent(metadata.userAgent())
                .oldValues(oldValues)
                .newValues(newValues)
                .build();

        auditLogRepository.save(entry);
    }

    private void verifyEntityHistoryAccess(String entityType, UUID entityId, UUID orgId, UUID userId) {
        boolean hasOrgAuditAccess = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_VIEW_AUDIT_LOG);
        if (hasOrgAuditAccess) {
            return;
        }

        boolean canViewAllProjects = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);

        switch (entityType) {
            case "TICKET" -> {
                Ticket ticket = ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(entityId, orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", entityId));
                if (!canViewAllProjects
                        && !projectMemberRepository.existsByProjectIdAndUserId(ticket.getProject().getId(), userId)) {
                    throw new BusinessRuleException("BR-005", "You do not have access to view audit history for this ticket");
                }
            }
            case "PROJECT" -> {
                Project project = projectRepository.findByIdAndOrganizationId(entityId, orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("Project", "id", entityId));
                if (!canViewAllProjects
                        && !projectMemberRepository.existsByProjectIdAndUserId(project.getId(), userId)) {
                    throw new BusinessRuleException("BR-005", "You do not have access to view audit history for this project");
                }
            }
            case "SUPPORT_REQUEST" -> {
                SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationId(entityId, orgId)
                        .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", entityId));
                boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);
                boolean isRequester = supportRequest.getRequester().getId().equals(userId);
                if (!isSupportAgent && !isRequester) {
                    throw new BusinessRuleException("SUP-006", "You do not have access to view audit history for this support request");
                }
            }
            default -> throw new BusinessRuleException(
                    "AUD-001",
                    "Organization audit log permission is required to inspect history for entity type: " + entityType);
        }
    }

    private User resolveCurrentActorReference() {
        try {
            UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
            return userRepository.getReferenceById(currentUserId);
        } catch (Exception ex) {
            return null; // System-triggered or unauthenticated background event
        }
    }

    private ClientRequestMetadata extractRequestMetadata() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attrs)) {
            return new ClientRequestMetadata(null, null);
        }
        HttpServletRequest request = attrs.getRequest();
        String forwardedFor = request.getHeader("X-Forwarded-For");
        String ip = StringUtils.hasText(forwardedFor)
                ? forwardedFor.split(",")[0].trim()
                : request.getRemoteAddr();
        String userAgent = request.getHeader("User-Agent");
        if (userAgent != null && userAgent.length() > 500) {
            userAgent = userAgent.substring(0, 500);
        }
        return new ClientRequestMetadata(ip, userAgent);
    }

    private record ClientRequestMetadata(String ipAddress, String userAgent) {
    }
}