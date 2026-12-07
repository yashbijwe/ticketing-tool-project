package com.sumpositive.itsupport.service;

import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.common.util.KeyGeneratorUtil;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.itsupport.dto.request.AddSupportCommentRequest;
import com.sumpositive.itsupport.dto.request.AssignSupportAgentRequest;
import com.sumpositive.itsupport.dto.request.CreateSupportRequest;
import com.sumpositive.itsupport.dto.request.ResolveSupportRequest;
import com.sumpositive.itsupport.dto.request.UpdateSupportStatusRequest;
import com.sumpositive.itsupport.dto.response.SupportQueueMetricsResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestDetailResponse;
import com.sumpositive.itsupport.dto.response.SupportRequestSummaryResponse;
import com.sumpositive.itsupport.entity.SupportComment;
import com.sumpositive.itsupport.entity.SupportRequest;
import com.sumpositive.itsupport.mapper.ItSupportMapper;
import com.sumpositive.itsupport.repository.SupportCommentRepository;
import com.sumpositive.itsupport.repository.SupportRequestRepository;
import com.sumpositive.itsupport.specification.SupportRequestSpecification;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.entity.TicketWatcher;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.ticket.repository.TicketWatcherRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ItSupportServiceImpl implements ItSupportService {

    private static final Set<SupportStatus> ACTIVE_QUEUE_STATUSES = EnumSet.of(
            SupportStatus.OPEN,
            SupportStatus.ASSIGNED,
            SupportStatus.IN_PROGRESS,
            SupportStatus.WAITING_FOR_USER,
            SupportStatus.ESCALATED
    );

    private final SupportRequestRepository supportRequestRepository;
    private final SupportCommentRepository supportCommentRepository;
    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final TicketRepository ticketRepository;
    private final TicketWatcherRepository ticketWatcherRepository;
    private final ItSupportMapper itSupportMapper;

    @Override
    public SupportQueueMetricsResponse getQueueStats() {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Instant now = Instant.now();
        Instant startOfTodayUtc = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);

        long total = supportRequestRepository.countByOrganizationId(orgId);
        long open = supportRequestRepository.countByOrganizationIdAndStatus(orgId, SupportStatus.OPEN);
        long inProgress = supportRequestRepository.countByOrganizationIdAndStatus(orgId, SupportStatus.IN_PROGRESS);
        long waiting = supportRequestRepository.countByOrganizationIdAndStatus(orgId, SupportStatus.WAITING_FOR_USER);
        long resolved = supportRequestRepository.countByOrganizationIdAndStatus(orgId, SupportStatus.RESOLVED);
        long closed = supportRequestRepository.countByOrganizationIdAndStatus(orgId, SupportStatus.CLOSED);
        long unassigned = supportRequestRepository.countByOrganizationIdAndAssignedAgentIsNullAndStatusIn(
                orgId, ACTIVE_QUEUE_STATUSES);
        long slaBreached = supportRequestRepository.countActiveSlaBreached(orgId, ACTIVE_QUEUE_STATUSES, now);
        long resolvedToday = supportRequestRepository.countResolvedSince(orgId, startOfTodayUtc);

        List<SupportRequest> resolvedRequests = supportRequestRepository
                .findAllByOrganizationIdAndResolvedAtIsNotNull(orgId);
        Double avgResolutionHours = null;
        if (!resolvedRequests.isEmpty()) {
            double totalHours = resolvedRequests.stream()
                    .mapToDouble(sr -> Duration.between(sr.getCreatedAt(), sr.getResolvedAt()).toMinutes() / 60.0)
                    .sum();
            avgResolutionHours = Math.round((totalHours / resolvedRequests.size()) * 100.0) / 100.0;
        }

        Map<String, Long> byCategory = new LinkedHashMap<>();
        for (Object[] row : supportRequestRepository.countGroupedByCategory(orgId)) {
            byCategory.put((String) row[0], ((Number) row[1]).longValue());
        }

        return SupportQueueMetricsResponse.builder()
                .totalRequests(total)
                .openRequests(open)
                .inProgressRequests(inProgress)
                .waitingOnUserRequests(waiting)
                .resolvedRequests(resolved)
                .closedRequests(closed)
                .unassignedRequests(unassigned)
                .slaBreachedRequests(slaBreached)
                .resolvedTodayCount(resolvedToday)
                .averageResolutionHours(avgResolutionHours)
                .requestsByCategory(byCategory)
                .build();
    }

    @Override
    public PagedResponse<SupportRequestSummaryResponse> getSupportRequests(
            String search,
            SupportStatus status,
            TicketPriority priority,
            String category,
            UUID assignedAgentId,
            boolean unassignedOnly,
            boolean slaBreachedOnly,
            Pageable pageable) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);

        Page<SupportRequest> requestPage = supportRequestRepository.findAll(
                SupportRequestSpecification.filterBy(
                        orgId,
                        currentUserId,
                        isSupportAgent,
                        search,
                        status,
                        priority,
                        category,
                        assignedAgentId,
                        unassignedOnly,
                        slaBreachedOnly),
                pageable);

        List<UUID> requestIds = requestPage.getContent().stream().map(SupportRequest::getId).toList();
        if (requestIds.isEmpty()) {
            return PagedResponse.from(requestPage, sr -> itSupportMapper.toSummaryResponse(sr, 0L));
        }

        Map<UUID, Long> commentCounts = supportCommentRepository.countCommentsByRequestIds(requestIds)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).longValue()));

        return PagedResponse.from(requestPage, sr -> itSupportMapper.toSummaryResponse(
                sr,
                commentCounts.getOrDefault(sr.getId(), 0L)));
    }

    @Override
    public SupportRequestDetailResponse getSupportRequestById(UUID requestId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);

        SupportRequest supportRequest = findAccessibleRequest(requestId, orgId, currentUserId, isSupportAgent);
        supportRequest.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));

        return itSupportMapper.toDetailResponse(supportRequest, isSupportAgent);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse createSupportRequest(CreateSupportRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        User requester = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        Department affectedDept = null;
        if (request.getAffectedDepartmentId() != null) {
            affectedDept = departmentRepository.findByIdAndOrganizationId(request.getAffectedDepartmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getAffectedDepartmentId()));
        } else {
            affectedDept = requester.getDepartment();
        }

        TicketPriority effectivePriority = request.getPriority() != null
                ? request.getPriority()
                : TicketPriority.MEDIUM;

        Instant now = Instant.now();
        Instant slaDueAt = calculateSlaDeadline(now, effectivePriority);
        long nextSeq = supportRequestRepository.countByOrganizationId(orgId) + 1;
        String requestNumber = KeyGeneratorUtil.formatSupportRequestCode("SUP", nextSeq);

        SupportRequest supportRequest = SupportRequest.builder()
                .organization(organization)
                .requestNumber(requestNumber)
                .subject(request.getSubject().trim())
                .description(request.getDescription())
                .category(request.getCategory().trim().toUpperCase(Locale.ROOT))
                .status(SupportStatus.OPEN)
                .priority(effectivePriority)
                .requester(requester)
                .affectedDepartment(affectedDept)
                .assetTag(StringUtils.hasText(request.getAssetTag()) ? request.getAssetTag().trim() : null)
                .slaDueAt(slaDueAt)
                .build();

        SupportRequest saved = supportRequestRepository.save(supportRequest);
        log.info("Submitted IT support request {} in organization {}", saved.getRequestNumber(), orgId);

        boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);
        return itSupportMapper.toDetailResponse(saved, isSupportAgent);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse assignSupportAgent(UUID requestId, AssignSupportAgentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationIdWithDetails(requestId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", requestId));

        ensureNotClosed(supportRequest);

        User agent = null;
        if (request.getAgentUserId() != null) {
            agent = userRepository.findByIdAndOrganizationId(request.getAgentUserId(), orgId)
                    .orElseThrow(() -> new BusinessRuleException("BR-001", "Assigned agent does not belong to this organization"));
            if (agent.getStatus() != UserStatus.ACTIVE) {
                throw new BusinessRuleException("BR-012", "Assigned IT support agent must be ACTIVE");
            }
        }

        supportRequest.setAssignedAgent(agent);
        if (agent != null && supportRequest.getStatus() == SupportStatus.OPEN) {
            supportRequest.setStatus(SupportStatus.IN_PROGRESS);
        }
        if (agent != null && supportRequest.getFirstRespondedAt() == null) {
            supportRequest.setFirstRespondedAt(Instant.now());
        }

        SupportRequest saved = supportRequestRepository.save(supportRequest);
        saved.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));

        log.info("Assigned IT support request {} to {}",
                saved.getRequestNumber(), agent != null ? agent.getEmail() : "UNASSIGNED");
        return itSupportMapper.toDetailResponse(saved, true);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse updateSupportStatus(UUID requestId, UpdateSupportStatusRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationIdWithDetails(requestId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", requestId));

        ensureNotClosed(supportRequest);

        SupportStatus targetStatus = request.getStatus();
        Instant now = Instant.now();

        supportRequest.setStatus(targetStatus);
        if (supportRequest.getFirstRespondedAt() == null && targetStatus != SupportStatus.OPEN) {
            supportRequest.setFirstRespondedAt(now);
        }
        if (targetStatus == SupportStatus.RESOLVED) {
            supportRequest.setResolvedAt(now);
        } else if (targetStatus == SupportStatus.CLOSED) {
            if (supportRequest.getResolvedAt() == null) {
                supportRequest.setResolvedAt(now);
            }
            supportRequest.setClosedAt(now);
        } else {
            supportRequest.setResolvedAt(null);
            supportRequest.setClosedAt(null);
        }

        if (StringUtils.hasText(request.getNote())) {
            User actor = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));
            supportCommentRepository.save(SupportComment.builder()
                    .supportRequest(supportRequest)
                    .author(actor)
                    .body(request.getNote().trim())
                    .internalNote(false)
                    .build());
        }

        SupportRequest saved = supportRequestRepository.save(supportRequest);
        saved.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));
        return itSupportMapper.toDetailResponse(saved, true);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse addComment(UUID requestId, AddSupportCommentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);

        SupportRequest supportRequest = findAccessibleRequest(requestId, orgId, currentUserId, isSupportAgent);
        ensureNotClosed(supportRequest);

        if (request.isInternalNote() && !isSupportAgent) {
            throw new BusinessRuleException("SUP-001", "Only IT Support agents can post internal notes");
        }

        User author = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        SupportComment comment = SupportComment.builder()
                .supportRequest(supportRequest)
                .author(author)
                .body(request.getBody().trim())
                .internalNote(request.isInternalNote())
                .build();
        supportCommentRepository.save(comment);

        if (isSupportAgent && supportRequest.getFirstRespondedAt() == null) {
            supportRequest.setFirstRespondedAt(Instant.now());
            supportRequestRepository.save(supportRequest);
        }

        supportRequest.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));
        return itSupportMapper.toDetailResponse(supportRequest, isSupportAgent);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse resolveSupportRequest(UUID requestId, ResolveSupportRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationIdWithDetails(requestId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", requestId));

        ensureNotClosed(supportRequest);

        Instant now = Instant.now();
        if (supportRequest.getAssignedAgent() == null) {
            User resolvingAgent = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));
            supportRequest.setAssignedAgent(resolvingAgent);
        }
        if (supportRequest.getFirstRespondedAt() == null) {
            supportRequest.setFirstRespondedAt(now);
        }

        supportRequest.setStatus(SupportStatus.RESOLVED);
        supportRequest.setResolutionNotes(request.getResolutionNotes().trim());
        supportRequest.setRootCauseCategory(StringUtils.hasText(request.getRootCauseCategory())
                ? request.getRootCauseCategory().trim()
                : null);
        supportRequest.setResolvedAt(now);

        SupportRequest saved = supportRequestRepository.save(supportRequest);
        saved.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));

        log.info("Resolved IT support request {}", saved.getRequestNumber());
        return itSupportMapper.toDetailResponse(saved, true);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse closeSupportRequest(UUID requestId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        boolean isSupportAgent = SecurityContextUtil.hasAuthority(PermissionCodes.SUPPORT_WORK_QUEUE);

        SupportRequest supportRequest = findAccessibleRequest(requestId, orgId, currentUserId, isSupportAgent);

        if (supportRequest.getStatus() == SupportStatus.CLOSED) {
            throw new BusinessRuleException("SUP-002", "Support request is already closed");
        }
        if (supportRequest.getStatus() != SupportStatus.RESOLVED && !isSupportAgent) {
            throw new BusinessRuleException("SUP-003", "Only resolved support requests can be closed by the requester");
        }

        Instant now = Instant.now();
        if (supportRequest.getResolvedAt() == null) {
            supportRequest.setResolvedAt(now);
        }
        supportRequest.setStatus(SupportStatus.CLOSED);
        supportRequest.setClosedAt(now);

        SupportRequest saved = supportRequestRepository.save(supportRequest);
        saved.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));

        log.info("Closed IT support request {}", saved.getRequestNumber());
        return itSupportMapper.toDetailResponse(saved, isSupportAgent);
    }

    @Override
    @Transactional
    public SupportRequestDetailResponse escalateToProjectTicket(UUID requestId, UUID targetProjectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationIdWithDetails(requestId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", requestId));

        ensureNotClosed(supportRequest);

        if (supportRequest.getLinkedTicket() != null) {
            throw new BusinessRuleException(
                    "SUP-004",
                    "Support request is already escalated to ticket " + supportRequest.getLinkedTicket().getTicketKey());
        }

        Project project = projectRepository.findByIdAndOrganizationIdForUpdate(targetProjectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", targetProjectId));

        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("SUP-005", "Cannot escalate a support request to an archived project");
        }

        User escalatingAgent = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        long seq = project.nextTicketSequence();
        String ticketKey = KeyGeneratorUtil.formatTicketCode(project.getProjectKey(), seq);

        String escalatedDescription = String.format(
                "Escalated from IT Support Request **%s** (Reported by %s <%s>)\n\n%s",
                supportRequest.getRequestNumber(),
                supportRequest.getRequester().getFullName(),
                supportRequest.getRequester().getEmail(),
                supportRequest.getDescription());

        Set<String> labels = new LinkedHashSet<>();
        labels.add("it-escalation");
        labels.add(supportRequest.getCategory().toLowerCase(Locale.ROOT));

        Ticket escalatedTicket = Ticket.builder()
                .organization(project.getOrganization())
                .project(project)
                .ticketKey(ticketKey)
                .sequenceNumber(seq)
                .type(TicketType.TASK)
                .title("[IT Support " + supportRequest.getRequestNumber() + "] " + supportRequest.getSubject())
                .description(escalatedDescription)
                .status(TicketStatus.OPEN)
                .priority(supportRequest.getPriority())
                .reporter(escalatingAgent)
                .labels(labels)
                .build();

        Ticket savedTicket = ticketRepository.save(escalatedTicket);

        ticketWatcherRepository.save(TicketWatcher.builder().ticket(savedTicket).user(escalatingAgent).build());
        if (!supportRequest.getRequester().getId().equals(escalatingAgent.getId())) {
            ticketWatcherRepository.save(TicketWatcher.builder()
                    .ticket(savedTicket)
                    .user(supportRequest.getRequester())
                    .build());
        }

        supportRequest.setLinkedTicket(savedTicket);
        supportRequest.setStatus(SupportStatus.ESCALATED);
        if (supportRequest.getAssignedAgent() == null) {
            supportRequest.setAssignedAgent(escalatingAgent);
        }
        if (supportRequest.getFirstRespondedAt() == null) {
            supportRequest.setFirstRespondedAt(Instant.now());
        }

        SupportRequest savedRequest = supportRequestRepository.save(supportRequest);
        savedRequest.setComments(supportCommentRepository.findAllBySupportRequestIdWithAuthor(requestId));

        log.info("Escalated support request {} to project ticket {}",
                savedRequest.getRequestNumber(), savedTicket.getTicketKey());
        return itSupportMapper.toDetailResponse(savedRequest, true);
    }

    private SupportRequest findAccessibleRequest(
            UUID requestId,
            UUID orgId,
            UUID userId,
            boolean isSupportAgent) {
        SupportRequest supportRequest = supportRequestRepository.findByIdAndOrganizationIdWithDetails(requestId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("SupportRequest", "id", requestId));

        boolean isRequester = supportRequest.getRequester().getId().equals(userId);
        if (!isSupportAgent && !isRequester) {
            throw new BusinessRuleException("SUP-006", "You do not have permission to view this IT support request");
        }
        return supportRequest;
    }

    private void ensureNotClosed(SupportRequest supportRequest) {
        if (supportRequest.getStatus() == SupportStatus.CLOSED) {
            throw new BusinessRuleException("SUP-007", "Closed IT support requests cannot be modified");
        }
    }

    private Instant calculateSlaDeadline(Instant createdAt, TicketPriority priority) {
        return switch (priority) {
            case CRITICAL -> createdAt.plus(4, ChronoUnit.HOURS);
            case HIGH -> createdAt.plus(8, ChronoUnit.HOURS);
            case MEDIUM -> createdAt.plus(24, ChronoUnit.HOURS);
            case LOW -> createdAt.plus(72, ChronoUnit.HOURS);
        };
    }
}