package com.sumpositive.ticket.service;

import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.common.util.KeyGeneratorUtil;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.dto.request.AssignTicketRequest;
import com.sumpositive.ticket.dto.request.ChangeTicketStatusRequest;
import com.sumpositive.ticket.dto.request.CreateTicketRequest;
import com.sumpositive.ticket.dto.request.UpdateTicketRequest;
import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.ticket.dto.response.TicketSummaryResponse;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.entity.TicketAttachment;
import com.sumpositive.ticket.entity.TicketComment;
import com.sumpositive.ticket.entity.TicketWatcher;
import com.sumpositive.ticket.mapper.TicketMapper;
import com.sumpositive.ticket.repository.TicketAttachmentRepository;
import com.sumpositive.ticket.repository.TicketCommentRepository;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.ticket.repository.TicketWatcherRepository;
import com.sumpositive.ticket.specification.TicketSpecification;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TicketServiceImpl implements TicketService {

    private static final Map<TicketStatus, Set<TicketStatus>> ALLOWED_TRANSITIONS = new EnumMap<>(TicketStatus.class);

    static {
        ALLOWED_TRANSITIONS.put(TicketStatus.OPEN, EnumSet.of(TicketStatus.ASSIGNED, TicketStatus.IN_PROGRESS, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.ASSIGNED, EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_PROGRESS, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.IN_PROGRESS, EnumSet.of(TicketStatus.OPEN, TicketStatus.IN_REVIEW, TicketStatus.RESOLVED, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.IN_REVIEW, EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.RESOLVED, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.RESOLVED, EnumSet.of(TicketStatus.IN_PROGRESS, TicketStatus.CLOSED));
        ALLOWED_TRANSITIONS.put(TicketStatus.CLOSED, EnumSet.of(TicketStatus.OPEN));
    }

    private final TicketRepository ticketRepository;
    private final TicketCommentRepository ticketCommentRepository;
    private final TicketAttachmentRepository ticketAttachmentRepository;
    private final TicketWatcherRepository ticketWatcherRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final PermissionEvaluatorService permissionEvaluator;
    private final UserRepository userRepository;
    private final TicketMapper ticketMapper;

    @Override
    public PagedResponse<TicketSummaryResponse> getTickets(
            UUID projectId,
            String search,
            TicketStatus status,
            TicketPriority priority,
            TicketType type,
            UUID assigneeId,
            UUID reporterId,
            boolean assignedToMe,
            boolean reportedByMe,
            Pageable pageable) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        UUID effectiveAssigneeId = assignedToMe ? currentUserId : assigneeId;
        UUID effectiveReporterId = reportedByMe ? currentUserId : reporterId;
        List<UUID> accessibleProjectIds = projectMemberRepository
                .findAllByUserIdAndProjectOrganizationId(currentUserId, orgId)
                .stream()
                .map(member -> member.getProject().getId())
                .filter(id -> permissionEvaluator.hasAssignedProjectPermission(
                        currentUserId, id, PermissionCodes.TICKET_VIEW))
                .toList();
        if (projectId != null && !accessibleProjectIds.contains(projectId)) {
            throw new AccessDeniedException("You do not have ticket access to this project");
        }

        Page<Ticket> ticketPage = ticketRepository.findAll(
                TicketSpecification.filterBy(
                        orgId,
                        accessibleProjectIds,
                        projectId,
                        search,
                        status,
                        priority,
                        type,
                        effectiveAssigneeId,
                        effectiveReporterId),
                pageable);

        List<UUID> ticketIds = ticketPage.getContent().stream().map(Ticket::getId).toList();
        if (ticketIds.isEmpty()) {
            return PagedResponse.from(ticketPage, t -> ticketMapper.toTicketSummaryResponse(t, 0L, 0L));
        }

        Map<UUID, Long> commentCounts = ticketCommentRepository.countCommentsByTicketIds(ticketIds)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).longValue()));

        Map<UUID, Long> attachmentCounts = ticketAttachmentRepository.countAttachmentsByTicketIds(ticketIds)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).longValue()));

        return PagedResponse.from(ticketPage, ticket -> ticketMapper.toTicketSummaryResponse(
                ticket,
                commentCounts.getOrDefault(ticket.getId(), 0L),
                attachmentCounts.getOrDefault(ticket.getId(), 0L)));
    }

    @Override
    public TicketDetailResponse getTicketById(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        verifyProjectReadAccess(ticket.getProject().getId(), currentUserId);
        return buildTicketDetail(ticket, currentUserId);
    }

    @Override
    public TicketDetailResponse getTicketByKey(String ticketKey) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByTicketKeyAndOrganizationIdWithDetails(ticketKey.trim(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "ticketKey", ticketKey));

        verifyProjectReadAccess(ticket.getProject().getId(), currentUserId);
        return buildTicketDetail(ticket, currentUserId);
    }

    @Override
    @Transactional
    public TicketDetailResponse createTicket(CreateTicketRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Project project = projectRepository.findByIdAndOrganizationIdForUpdate(request.getProjectId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", request.getProjectId()));

        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("TKT-001", "Cannot create tickets in an archived project");
        }

        verifyProjectPermission(project.getId(), currentUserId, PermissionCodes.TICKET_CREATE);

        User reporter = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        User assignee = resolveProjectAssignee(request.getAssigneeUserId(), project.getId(), orgId);

        Ticket parentTicket = null;
        if (request.getParentTicketId() != null) {
            parentTicket = ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(request.getParentTicketId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("ParentTicket", "id", request.getParentTicketId()));
            if (!parentTicket.getProject().getId().equals(project.getId())) {
                throw new BusinessRuleException("TKT-002", "Parent ticket must belong to the same project");
            }
        }

        long seq = project.nextTicketSequence();
        String generatedTicketKey = KeyGeneratorUtil.formatTicketCode(project.getProjectKey(), seq);

        Ticket ticket = Ticket.builder()
                .organization(project.getOrganization())
                .project(project)
                .ticketKey(generatedTicketKey)
                .sequenceNumber(seq)
                .type(request.getType())
                .title(request.getTitle().trim())
                .description(request.getDescription())
                .status(TicketStatus.OPEN)
                .priority(request.getPriority() != null ? request.getPriority() : project.getDefaultPriority())
                .assignee(assignee)
                .reporter(reporter)
                .parentTicket(parentTicket)
                .storyPoints(request.getStoryPoints())
                .dueDate(request.getDueDate())
                .labels(normalizeLabels(request.getLabels()))
                .build();

        Ticket saved = ticketRepository.save(ticket);

        ticketWatcherRepository.save(TicketWatcher.builder().ticket(saved).user(reporter).build());
        if (assignee != null && !assignee.getId().equals(reporter.getId())) {
            ticketWatcherRepository.save(TicketWatcher.builder().ticket(saved).user(assignee).build());
        }

        log.info("Created ticket {} in project {}", saved.getTicketKey(), project.getProjectKey());
        return buildTicketDetail(saved, currentUserId);
    }

    @Override
    @Transactional
    public TicketDetailResponse updateTicket(UUID ticketId, UpdateTicketRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        ensureProjectIsActive(ticket.getProject());
        verifyProjectWriteAccess(ticket.getProject().getId(), currentUserId);

        User assignee = resolveProjectAssignee(request.getAssigneeUserId(), ticket.getProject().getId(), orgId);

        Ticket parentTicket = null;
        if (request.getParentTicketId() != null) {
            if (request.getParentTicketId().equals(ticket.getId())) {
                throw new BusinessRuleException("TKT-003", "A ticket cannot be its own parent");
            }
            parentTicket = ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(request.getParentTicketId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("ParentTicket", "id", request.getParentTicketId()));
            if (!parentTicket.getProject().getId().equals(ticket.getProject().getId())) {
                throw new BusinessRuleException("TKT-002", "Parent ticket must belong to the same project");
            }
        }

        ticket.setType(request.getType());
        ticket.setTitle(request.getTitle().trim());
        ticket.setDescription(request.getDescription());
        ticket.setPriority(request.getPriority());
        ticket.setAssignee(assignee);
        ticket.setParentTicket(parentTicket);
        ticket.setStoryPoints(request.getStoryPoints());
        ticket.setDueDate(request.getDueDate());

        ticket.getLabels().clear();
        ticket.getLabels().addAll(normalizeLabels(request.getLabels()));

        Ticket saved = ticketRepository.save(ticket);
        return buildTicketDetail(saved, currentUserId);
    }

    @Override
    @Transactional
    public TicketDetailResponse changeTicketStatus(UUID ticketId, ChangeTicketStatusRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        ensureProjectIsActive(ticket.getProject());
        boolean isAssignee = ticket.getAssignee() != null && ticket.getAssignee().getId().equals(currentUserId);
        boolean canChangeStatus = permissionEvaluator.hasProjectPermission(
                currentUserId, ticket.getProject().getId(), PermissionCodes.TICKET_CHANGE_STATUS);
        if (!isAssignee && !canChangeStatus) {
            throw new BusinessRuleException("TKT-STATUS-001", "You must be the ticket assignee or have project status permission");
        }
        verifyProjectWriteAccess(ticket.getProject().getId(), currentUserId);

        TicketStatus currentStatus = ticket.getStatus();
        TicketStatus targetStatus = request.getStatus();

        if (currentStatus == targetStatus) {
            return buildTicketDetail(ticket, currentUserId);
        }

        Set<TicketStatus> allowedNext = ALLOWED_TRANSITIONS.getOrDefault(currentStatus, Set.of());
        if (!allowedNext.contains(targetStatus)) {
            throw new BusinessRuleException(
                    "TKT-004",
                    "Invalid status transition from " + currentStatus + " to " + targetStatus);
        }

        Instant now = Instant.now();
        ticket.setStatus(targetStatus);
        if (targetStatus == TicketStatus.RESOLVED) {
            ticket.setResolvedAt(now);
        } else if (targetStatus == TicketStatus.CLOSED) {
            if (ticket.getResolvedAt() == null) {
                ticket.setResolvedAt(now);
            }
            ticket.setClosedAt(now);
        } else if (targetStatus == TicketStatus.OPEN || targetStatus == TicketStatus.IN_PROGRESS) {
            ticket.setClosedAt(null);
        }

        if (StringUtils.hasText(request.getComment())) {
            User actor = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));
            TicketComment transitionComment = TicketComment.builder()
                    .ticket(ticket)
                    .author(actor)
                    .body(request.getComment().trim())
                    .internalNote(false)
                    .build();
            ticketCommentRepository.save(transitionComment);
        }

        Ticket saved = ticketRepository.save(ticket);
        log.info("Transitioned ticket {} from {} to {}", saved.getTicketKey(), currentStatus, targetStatus);
        return buildTicketDetail(saved, currentUserId);
    }

    @Override
    @Transactional
    public TicketDetailResponse assignTicket(UUID ticketId, AssignTicketRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        ensureProjectIsActive(ticket.getProject());
        verifyProjectWriteAccess(ticket.getProject().getId(), currentUserId);

        User newAssignee = resolveProjectAssignee(request.getAssigneeUserId(), ticket.getProject().getId(), orgId);
        ticket.setAssignee(newAssignee);

        if (newAssignee != null && !ticketWatcherRepository.existsByTicketIdAndUserId(ticketId, newAssignee.getId())) {
            ticketWatcherRepository.save(TicketWatcher.builder().ticket(ticket).user(newAssignee).build());
        }

        Ticket saved = ticketRepository.save(ticket);
        log.info("Assigned ticket {} to {}", saved.getTicketKey(), newAssignee != null ? newAssignee.getEmail() : "UNASSIGNED");
        return buildTicketDetail(saved, currentUserId);
    }

    @Override
    @Transactional
    public void deleteTicket(UUID ticketId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Ticket ticket = ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(ticketId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Ticket", "id", ticketId));

        ensureProjectIsActive(ticket.getProject());
        boolean isOrganizationAdmin = userOrgRoleRepository.findByOrganizationIdAndUserIdWithPermissions(orgId, currentUserId)
                .map(assignment -> "ORG_ADMIN".equals(assignment.getRole().getRoleCode())
                        || "PROJECT_MANAGER".equals(assignment.getRole().getRoleCode()))
                .orElse(false);
        boolean isProjectAdminOrManager = projectMemberRepository.findByProjectIdAndUserId(ticket.getProject().getId(), currentUserId)
                .map(member -> "PROJECT_ADMIN".equals(member.getProjectRole())
                        || "PROJECT_MANAGER".equals(member.getProjectRole()))
                .orElse(false);
        if (!isOrganizationAdmin && !isProjectAdminOrManager) {
            throw new BusinessRuleException(
                    "TKT-DELETE-001",
                    "Only Organization Admins, Project Admins, and Project Managers can delete tickets");
        }

        ticket.setDeleted(true);
        ticketRepository.save(ticket);
        log.info("Soft-deleted ticket {} ({})", ticket.getId(), ticket.getTicketKey());
    }

    private TicketDetailResponse buildTicketDetail(Ticket ticket, UUID currentUserId) {
        List<TicketComment> comments = ticketCommentRepository.findAllByTicketIdWithAuthor(ticket.getId());
        List<TicketAttachment> attachments = ticketAttachmentRepository.findAllByTicketIdWithUploader(ticket.getId());

        boolean watched = ticketWatcherRepository.existsByTicketIdAndUserId(ticket.getId(), currentUserId);
        long watchersCount = ticketWatcherRepository.countByTicketId(ticket.getId());

        return ticketMapper.toTicketDetailResponse(ticket, comments, attachments, watched, watchersCount, List.of());
    }

    private User resolveProjectAssignee(UUID assigneeUserId, UUID projectId, UUID orgId) {
        if (assigneeUserId == null) {
            return null;
        }
        User assignee = userRepository.findByIdAndOrganizationId(assigneeUserId, orgId)
                .orElseThrow(() -> new BusinessRuleException("BR-001", "Assignee does not belong to this organization"));

        if (assignee.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException("BR-012", "Assignee must have ACTIVE user status");
        }

        if (!projectMemberRepository.existsByProjectIdAndUserId(projectId, assigneeUserId)) {
            throw new BusinessRuleException("TKT-005", "Assignee must be a member of the project");
        }
        return assignee;
    }

    private void verifyProjectReadAccess(UUID projectId, UUID userId) {
        verifyProjectPermission(projectId, userId, PermissionCodes.TICKET_VIEW);
    }

    private void verifyProjectPermission(UUID projectId, UUID userId, String permissionCode) {
        if (!permissionEvaluator.hasAssignedProjectPermission(userId, projectId, permissionCode)) {
            throw new AccessDeniedException("You do not have " + permissionCode + " permission for this project");
        }
    }

    private void verifyProjectWriteAccess(UUID projectId, UUID userId) {
        boolean isOrgAdmin = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);
        if (!isOrgAdmin && !projectMemberRepository.existsByProjectIdAndUserId(projectId, userId)) {
            throw new BusinessRuleException("BR-005", "You must be a member of this project to modify tickets");
        }
    }

    private void ensureProjectIsActive(Project project) {
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("TKT-001", "Cannot modify tickets in an archived project");
        }
    }

    private Set<String> normalizeLabels(Set<String> rawLabels) {
        if (rawLabels == null || rawLabels.isEmpty()) {
            return new LinkedHashSet<>();
        }
        return rawLabels.stream()
                .filter(Objects::nonNull)
                .map(l -> l.trim().toLowerCase(Locale.ROOT))
                .filter(StringUtils::hasText)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }
}