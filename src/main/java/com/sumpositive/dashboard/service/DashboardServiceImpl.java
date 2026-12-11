package com.sumpositive.dashboard.service;

import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.dashboard.dto.request.DashboardFilterRequest;
import com.sumpositive.dashboard.dto.response.MyWorkDashboardResponse;
import com.sumpositive.dashboard.dto.response.ProjectOverviewStatsResponse;
import com.sumpositive.dashboard.repository.DashboardQueryRepository;
import com.sumpositive.itsupport.entity.SupportRequest;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DashboardServiceImpl implements DashboardService {

    private static final String ROLE_PROJECT_ADMIN = "PROJECT_ADMIN";
    private static final String ROLE_PROJECT_MANAGER = "PROJECT_MANAGER";
    private static final int FOCUS_TICKETS_LIMIT = 10;
    private static final int UPCOMING_DEADLINES_LIMIT = 10;
    private static final int OPEN_SUPPORT_REQUESTS_LIMIT = 5;

    private final DashboardQueryRepository dashboardQueryRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;

    @Override
    public MyWorkDashboardResponse getMyWorkDashboard(DashboardFilterRequest filter) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        DashboardFilterRequest effectiveFilter = filter != null ? filter : new DashboardFilterRequest();

        User user = userRepository.findByIdAndOrganizationId(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        LocalDate sevenDaysOut = today.plusDays(7);

        Map<TicketStatus, Long> statusCounts = dashboardQueryRepository.countAssignedTicketsByStatus(orgId, currentUserId);
        Map<TicketPriority, Long> priorityCounts = dashboardQueryRepository.countAssignedOpenTicketsByPriority(orgId, currentUserId);

        long openCount = statusCounts.getOrDefault(TicketStatus.OPEN, 0L);
        long assignedCount = statusCounts.getOrDefault(TicketStatus.ASSIGNED, 0L);
        long inProgressCount = statusCounts.getOrDefault(TicketStatus.IN_PROGRESS, 0L);
        long inReviewCount = statusCounts.getOrDefault(TicketStatus.IN_REVIEW, 0L);
        long totalAssignedOpen = openCount + assignedCount + inProgressCount + inReviewCount;

        long criticalOrHigh = priorityCounts.getOrDefault(TicketPriority.CRITICAL, 0L)
                + priorityCounts.getOrDefault(TicketPriority.HIGH, 0L);

        long overdueCount = dashboardQueryRepository.countAssignedOverdueTickets(orgId, currentUserId, today);
        long dueNextSevenDays = dashboardQueryRepository.countAssignedTicketsDueBetween(
                orgId, currentUserId, today, sevenDaysOut);
        long reportedOpenCount = dashboardQueryRepository.countReportedOpenTickets(orgId, currentUserId);

        List<ProjectMember> memberships = projectMemberRepository.findAllByUserIdWithProject(currentUserId);
        List<ProjectMember> accessibleMemberships = memberships.stream()
                .filter(pm -> pm.getProject().getOrganization().getId().equals(orgId))
                .filter(pm -> effectiveFilter.isIncludeArchivedProjects()
                        || pm.getProject().getStatus() == ProjectStatus.ACTIVE)
                .filter(pm -> effectiveFilter.getDepartmentId() == null
                        || (pm.getProject().getDepartment() != null
                        && pm.getProject().getDepartment().getId().equals(effectiveFilter.getDepartmentId())))
                .toList();

        List<UUID> projectIds = accessibleMemberships.stream()
                .map(pm -> pm.getProject().getId())
                .toList();

        Map<UUID, Long> myOpenByProject = projectIds.isEmpty()
                ? Map.of()
                : dashboardQueryRepository.countOpenTicketsByProjectForUser(orgId, currentUserId, projectIds)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).longValue()));

        Map<UUID, Long> totalOpenByProject = projectIds.isEmpty()
                ? Map.of()
                : dashboardQueryRepository.countTotalOpenTicketsByProjects(orgId, projectIds)
                .stream()
                .collect(Collectors.toMap(row -> (UUID) row[0], row -> ((Number) row[1]).longValue()));

        List<MyWorkDashboardResponse.AccessibleProjectDto> projectDtos = accessibleMemberships.stream()
                .map(pm -> {
                    Project project = pm.getProject();
                    return MyWorkDashboardResponse.AccessibleProjectDto.builder()
                            .projectId(project.getId())
                            .projectKey(project.getProjectKey())
                            .name(project.getName())
                            .status(project.getStatus())
                            .myRole(pm.getProjectRole())
                            .myOpenTicketsCount(myOpenByProject.getOrDefault(project.getId(), 0L))
                            .totalOpenTicketsCount(totalOpenByProject.getOrDefault(project.getId(), 0L))
                            .build();
                })
                .toList();

        List<MyWorkDashboardResponse.AssignedTicketItemDto> focusTickets = dashboardQueryRepository
                .findUserFocusTickets(orgId, currentUserId, FOCUS_TICKETS_LIMIT)
                .stream()
                .filter(t -> effectiveFilter.getProjectId() == null
                        || t.getProject().getId().equals(effectiveFilter.getProjectId()))
                .map(t -> toAssignedTicketItem(t, today))
                .toList();

        List<MyWorkDashboardResponse.UpcomingDeadlineDto> upcomingDeadlines = dashboardQueryRepository
                .findUserUpcomingDeadlines(orgId, currentUserId, sevenDaysOut, UPCOMING_DEADLINES_LIMIT)
                .stream()
                .filter(t -> effectiveFilter.getProjectId() == null
                        || t.getProject().getId().equals(effectiveFilter.getProjectId()))
                .map(t -> toUpcomingDeadline(t, today))
                .toList();

        List<SupportRequest> openSupport = dashboardQueryRepository
                .findUserOpenSupportRequests(orgId, currentUserId, OPEN_SUPPORT_REQUESTS_LIMIT);

        List<MyWorkDashboardResponse.MySupportRequestItemDto> supportDtos = openSupport.stream()
                .map(this::toSupportRequestItem)
                .toList();

        MyWorkDashboardResponse.PersonalKpisDto kpis = MyWorkDashboardResponse.PersonalKpisDto.builder()
                .totalAssignedOpenTickets(totalAssignedOpen)
                .inProgressTickets(inProgressCount)
                .criticalOrHighTickets(criticalOrHigh)
                .overdueTickets(overdueCount)
                .dueNextSevenDays(dueNextSevenDays)
                .reportedOpenTickets(reportedOpenCount)
                .activeProjectsCount(accessibleMemberships.size())
                .openItSupportRequests(supportDtos.size())
                .build();

        return MyWorkDashboardResponse.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .organizationId(organization.getId())
                .organizationName(organization.getName())
                .kpis(kpis)
                .assignedTicketsByStatus(statusCounts)
                .assignedTicketsByPriority(priorityCounts)
                .focusTickets(focusTickets)
                .upcomingDeadlines(upcomingDeadlines)
                .myProjects(projectDtos)
                .openSupportRequests(supportDtos)
                .build();
    }

    @Override
    public ProjectOverviewStatsResponse getProjectOverviewStats(UUID projectId, DashboardFilterRequest filter) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        DashboardFilterRequest effectiveFilter = filter != null ? filter : new DashboardFilterRequest();

        Project project = projectRepository.findByIdAndOrganizationIdWithDetails(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        boolean canViewAllOrgProjects = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);
        if (!canViewAllOrgProjects && !projectMemberRepository.existsByProjectIdAndUserId(projectId, currentUserId)) {
            throw new BusinessRuleException("BR-005", "You do not have access to view analytics for this project");
        }

        Instant startInstant = effectiveFilter.getStartDate() != null
                ? effectiveFilter.getStartDate().atStartOfDay().toInstant(ZoneOffset.UTC)
                : null;
        Instant endInstant = effectiveFilter.getEndDate() != null
                ? effectiveFilter.getEndDate().plusDays(1).atStartOfDay().toInstant(ZoneOffset.UTC).minusNanos(1)
                : null;

        Map<TicketStatus, Long> byStatus = dashboardQueryRepository
                .countProjectTicketsByStatus(projectId, startInstant, endInstant);
        Map<TicketPriority, Long> byPriority = dashboardQueryRepository
                .countProjectTicketsByPriority(projectId, startInstant, endInstant);
        Map<TicketType, Long> byType = dashboardQueryRepository
                .countProjectTicketsByType(projectId, startInstant, endInstant);

        long open = byStatus.getOrDefault(TicketStatus.OPEN, 0L);
        long assigned = byStatus.getOrDefault(TicketStatus.ASSIGNED, 0L);
        long inProgress = byStatus.getOrDefault(TicketStatus.IN_PROGRESS, 0L);
        long inReview = byStatus.getOrDefault(TicketStatus.IN_REVIEW, 0L);
        long resolved = byStatus.getOrDefault(TicketStatus.RESOLVED, 0L);
        long closed = byStatus.getOrDefault(TicketStatus.CLOSED, 0L);
        long total = open + assigned + inProgress + inReview + resolved + closed;

        long terminalCount = resolved + closed;
        double completionPct = total == 0 ? 0.0 : Math.round((terminalCount * 1000.0) / total) / 10.0;

        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        long unassigned = dashboardQueryRepository.countProjectUnassignedTickets(projectId);
        long overdue = dashboardQueryRepository.countProjectOverdueTickets(projectId, today);

        Object[] pointsRow = dashboardQueryRepository.sumProjectStoryPoints(projectId);
        long totalStoryPoints = pointsRow != null && pointsRow.length > 0 && pointsRow[0] != null
                ? ((Number) pointsRow[0]).longValue()
                : 0L;
        long completedStoryPoints = pointsRow != null && pointsRow.length > 1 && pointsRow[1] != null
                ? ((Number) pointsRow[1]).longValue()
                : 0L;

        List<ProjectMember> members = projectMemberRepository.findAllByProjectIdWithUser(projectId);
        Map<UUID, long[]> workloadMap = new LinkedHashMap<>();
        for (Object[] row : dashboardQueryRepository.aggregateProjectMemberWorkload(projectId)) {
            UUID assigneeId = (UUID) row[0];
            workloadMap.put(assigneeId, new long[]{
                    row[1] != null ? ((Number) row[1]).longValue() : 0L,
                    row[2] != null ? ((Number) row[2]).longValue() : 0L,
                    row[3] != null ? ((Number) row[3]).longValue() : 0L,
                    row[4] != null ? ((Number) row[4]).longValue() : 0L
            });
        }

        List<ProjectOverviewStatsResponse.MemberWorkloadDto> memberWorkloads = new ArrayList<>();
        String leadFullName = project.getLeadUser() != null ? project.getLeadUser().getFullName() : null;
        for (ProjectMember member : members) {
            User memberUser = member.getUser();
            if (leadFullName == null && (ROLE_PROJECT_ADMIN.equals(member.getProjectRole())
                    || ROLE_PROJECT_MANAGER.equals(member.getProjectRole()))) {
                leadFullName = memberUser.getFullName();
            }
            long[] stats = workloadMap.getOrDefault(memberUser.getId(), new long[]{0L, 0L, 0L, 0L});
            memberWorkloads.add(ProjectOverviewStatsResponse.MemberWorkloadDto.builder()
                    .userId(memberUser.getId())
                    .fullName(memberUser.getFullName())
                    .email(memberUser.getEmail())
                    .projectRole(member.getProjectRole())
                    .openTicketsCount(stats[0])
                    .inProgressTicketsCount(stats[1])
                    .resolvedTicketsCount(stats[2])
                    .assignedStoryPoints(stats[3])
                    .build());
        }

        int recentLimit = effectiveFilter.getRecentActivityLimit() > 0
                ? Math.min(effectiveFilter.getRecentActivityLimit(), 50)
                : 10;

        List<ProjectOverviewStatsResponse.RecentTicketDto> recentTickets = dashboardQueryRepository
                .findRecentProjectTickets(projectId, recentLimit)
                .stream()
                .map(this::toRecentTicketDto)
                .toList();

        ProjectOverviewStatsResponse.ProjectHealthMetricsDto metrics =
                ProjectOverviewStatsResponse.ProjectHealthMetricsDto.builder()
                        .totalTickets(total)
                        .openTickets(open)
                        .inProgressTickets(inProgress)
                        .resolvedTickets(resolved)
                        .closedTickets(closed)
                        .reopenedTickets(0L)
                        .unassignedTickets(unassigned)
                        .overdueTickets(overdue)
                        .completionPercentage(completionPct)
                        .totalStoryPoints(totalStoryPoints)
                        .completedStoryPoints(completedStoryPoints)
                        .activeMembersCount(members.size())
                        .build();

        return ProjectOverviewStatsResponse.builder()
                .projectId(project.getId())
                .projectKey(project.getProjectKey())
                .projectName(project.getName())
                .status(project.getStatus())
                .departmentName(project.getDepartment() != null ? project.getDepartment().getName() : null)
                .leadFullName(leadFullName)
                .startDate(project.getStartDate())
                .targetEndDate(project.getTargetEndDate())
                .metrics(metrics)
                .ticketsByStatus(byStatus)
                .ticketsByPriority(byPriority)
                .ticketsByType(byType)
                .memberWorkloads(memberWorkloads)
                .recentTickets(recentTickets)
                .build();
    }

    private MyWorkDashboardResponse.AssignedTicketItemDto toAssignedTicketItem(Ticket ticket, LocalDate today) {
        boolean overdue = ticket.getDueDate() != null && ticket.getDueDate().isBefore(today);
        return MyWorkDashboardResponse.AssignedTicketItemDto.builder()
                .id(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .projectId(ticket.getProject().getId())
                .projectKey(ticket.getProject().getProjectKey())
                .projectName(ticket.getProject().getName())
                .type(ticket.getType())
                .title(ticket.getTitle())
                .status(ticket.getStatus())
                .priority(ticket.getPriority())
                .dueDate(ticket.getDueDate())
                .overdue(overdue)
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }

    private MyWorkDashboardResponse.UpcomingDeadlineDto toUpcomingDeadline(Ticket ticket, LocalDate today) {
        long daysRemaining = ticket.getDueDate() != null
                ? ChronoUnit.DAYS.between(today, ticket.getDueDate())
                : 0L;
        return MyWorkDashboardResponse.UpcomingDeadlineDto.builder()
                .ticketId(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .title(ticket.getTitle())
                .projectKey(ticket.getProject().getProjectKey())
                .priority(ticket.getPriority())
                .status(ticket.getStatus())
                .dueDate(ticket.getDueDate())
                .daysRemaining(daysRemaining)
                .build();
    }

    private MyWorkDashboardResponse.MySupportRequestItemDto toSupportRequestItem(SupportRequest request) {
        return MyWorkDashboardResponse.MySupportRequestItemDto.builder()
                .id(request.getId())
                .requestNumber(request.getRequestNumber())
                .subject(request.getSubject())
                .category(request.getCategory())
                .status(request.getStatus())
                .priority(request.getPriority())
                .slaDueAt(request.getSlaDueAt())
                .slaBreached(request.isSlaBreached())
                .createdAt(request.getCreatedAt())
                .build();
    }

    private ProjectOverviewStatsResponse.RecentTicketDto toRecentTicketDto(Ticket ticket) {
        return ProjectOverviewStatsResponse.RecentTicketDto.builder()
                .id(ticket.getId())
                .ticketKey(ticket.getTicketKey())
                .title(ticket.getTitle())
                .type(ticket.getType())
                .status(ticket.getStatus())
                .priority(ticket.getPriority())
                .assigneeName(ticket.getAssignee() != null ? ticket.getAssignee().getFullName() : null)
                .updatedAt(ticket.getUpdatedAt())
                .build();
    }
}