package com.sumpositive.project.service;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.platform.entity.ProjectTemplate;
import com.sumpositive.platform.repository.ProjectTemplateRepository;
import com.sumpositive.project.dto.request.AddProjectMemberRequest;
import com.sumpositive.project.dto.request.CreateProjectRequest;
import com.sumpositive.project.dto.request.UpdateProjectRequest;
import com.sumpositive.project.dto.response.ProjectCardResponse;
import com.sumpositive.project.dto.response.ProjectDetailResponse;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.mapper.ProjectMapper;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.project.specification.ProjectSpecification;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectServiceImpl implements ProjectService {

    private static final String ROLE_PROJECT_ADMIN = "PROJECT_ADMIN";

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;
    private final ProjectTemplateRepository projectTemplateRepository;
    private final UserRepository userRepository;
    private final TicketRepository ticketRepository;
    private final RoleRepository roleRepository;
    private final ProjectMapper projectMapper;

    @Override
    public PagedResponse<ProjectCardResponse> getProjects(
            String search,
            ProjectStatus status,
            UUID departmentId,
            Pageable pageable) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        boolean canViewAllOrgProjects = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);

        Page<Project> projectPage = projectRepository.findAll(
                ProjectSpecification.filterBy(
                        orgId,
                        currentUserId,
                        canViewAllOrgProjects,
                        search,
                        status,
                        departmentId),
                pageable);

        List<UUID> projectIds = projectPage.getContent().stream().map(Project::getId).toList();
        if (projectIds.isEmpty()) {
            return PagedResponse.from(projectPage, p -> projectMapper.toProjectCardResponse(p, null, 0, 0, 0));
        }

        Map<UUID, String> userRolesByProjectId = projectMemberRepository
                .findAllByUserIdAndProjectIdIn(currentUserId, projectIds)
                .stream()
                .collect(Collectors.toMap(
                        pm -> pm.getProject().getId(),
                        ProjectMember::getProjectRole,
                        (existing, replacement) -> existing));

        Map<UUID, Long> memberCountsByProjectId = projectMemberRepository
                .countMembersByProjectIds(projectIds)
                .stream()
                .collect(Collectors.toMap(
                        row -> (UUID) row[0],
                        row -> ((Number) row[1]).longValue()));

        Page<ProjectCardResponse> cards = projectPage.map(project -> {
            UUID projectId = project.getId();
            long totalTickets = ticketRepository.countByProjectId(projectId);
            long closedTickets = ticketRepository.countByProjectIdAndStatusIn(
                    projectId, List.of(TicketStatus.RESOLVED, TicketStatus.CLOSED));
            long openTickets = Math.max(0L, totalTickets - closedTickets);

            return projectMapper.toProjectCardResponse(
                    project,
                    userRolesByProjectId.get(projectId),
                    memberCountsByProjectId.getOrDefault(projectId, 0L),
                    openTickets,
                    totalTickets);
        });

        return PagedResponse.from(cards);
    }

    @Override
    public ProjectDetailResponse getProjectById(UUID projectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        Project project = projectRepository.findByIdAndOrganizationIdWithDetails(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        String currentUserRole = projectMemberRepository.findByProjectIdAndUserId(projectId, currentUserId)
                .map(ProjectMember::getProjectRole)
                .orElse(null);

        boolean canViewAllOrgProjects = SecurityContextUtil.hasAuthority(PermissionCodes.ORG_CREATE_PROJECT);
        if (currentUserRole == null && !canViewAllOrgProjects) {
            throw new BusinessRuleException(
                    "BR-005",
                    "You must be a project member or organization project manager to view this project");
        }

        ProjectDetailResponse.TicketMetricsDto metrics = buildTicketMetrics(projectId);
        return projectMapper.toProjectDetailResponse(project, currentUserRole, metrics);
    }

    @Override
    @Transactional
    public ProjectDetailResponse createProject(CreateProjectRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        String trimmedName = request.getName().trim();
        String normalizedKey = request.getProjectKey().trim().toUpperCase(Locale.ROOT);

        // BR-006: Project key and name must be unique within the organization
        if (projectRepository.existsByOrganizationIdAndProjectKeyIgnoreCase(orgId, normalizedKey)) {
            throw new DuplicateResourceException("Project", "projectKey", normalizedKey);
        }
        if (projectRepository.existsByOrganizationIdAndNameIgnoreCase(orgId, trimmedName)) {
            throw new DuplicateResourceException("Project", "name", trimmedName);
        }

        validateDateRange(request.getStartDate(), request.getTargetEndDate());

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        ProjectTemplate template = null;
        if (request.getTemplateId() != null) {
            template = projectTemplateRepository.findById(request.getTemplateId())
                    .orElseThrow(() -> new ResourceNotFoundException("ProjectTemplate", "id", request.getTemplateId()));
        }

        // BR-007: Mandatory active project lead
        User leadUser = resolveActiveOrgUser(request.getLeadUserId(), orgId);

        Project project = Project.builder()
                .organization(organization)
                .name(trimmedName)
                .projectKey(normalizedKey)
                .description(request.getDescription())
                .status(ProjectStatus.ACTIVE)
                .defaultPriority(request.getDefaultPriority() != null
                        ? request.getDefaultPriority()
                        : organization.getSettings() != null
                                ? organization.getSettings().getDefaultPriority()
                                : TicketPriority.MEDIUM)
                .department(department)
                .template(template)
                .leadUser(leadUser)
                .startDate(request.getStartDate())
                .targetEndDate(request.getTargetEndDate())
                .createdBy(actorEmail)
                .build();

        // Build deduplicated initial member map; ensure lead is enrolled as PROJECT_ADMIN (BR-007)
        Map<UUID, String> memberRoles = new LinkedHashMap<>();
        if (request.getInitialMembers() != null) {
            for (AddProjectMemberRequest m : request.getInitialMembers()) {
                Role resolvedRole = resolveProjectRole(orgId, m.getProjectRole());
                memberRoles.put(m.getUserId(), resolvedRole.getRoleCode());
            }
        }
        memberRoles.putIfAbsent(leadUser.getId(), ROLE_PROJECT_ADMIN);

        boolean hasProjectAdmin = memberRoles.values().stream()
                .anyMatch(ROLE_PROJECT_ADMIN::equals);
        if (!hasProjectAdmin) {
            memberRoles.put(leadUser.getId(), ROLE_PROJECT_ADMIN);
        }

        for (Map.Entry<UUID, String> entry : memberRoles.entrySet()) {
            User memberUser = entry.getKey().equals(leadUser.getId())
                    ? leadUser
                    : resolveActiveOrgUser(entry.getKey(), orgId);

            project.getMembers().add(ProjectMember.builder()
                    .project(project)
                    .user(memberUser)
                    .projectRole(entry.getValue())
                    .assignedBy(actorEmail)
                    .build());
        }

        Project saved = projectRepository.save(project);
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        String currentUserRole = memberRoles.get(currentUserId);

        log.info("Created project '{}' ({}) in organization {}", saved.getName(), saved.getProjectKey(), orgId);
        return projectMapper.toProjectDetailResponse(saved, currentUserRole, buildTicketMetrics(saved.getId()));
    }

    @Override
    @Transactional
    public ProjectDetailResponse updateProject(UUID projectId, UpdateProjectRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        Project project = projectRepository.findByIdAndOrganizationIdWithDetails(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        String trimmedName = request.getName().trim();
        if (projectRepository.existsByOrganizationIdAndNameIgnoreCaseAndIdNot(orgId, trimmedName, projectId)) {
            throw new DuplicateResourceException("Project", "name", trimmedName);
        }

        validateDateRange(request.getStartDate(), request.getTargetEndDate());

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        User newLead = resolveActiveOrgUser(request.getLeadUserId(), orgId);

        project.setName(trimmedName);
        project.setDescription(request.getDescription());
        project.setDepartment(department);
        project.setLeadUser(newLead);
        project.setDefaultPriority(request.getDefaultPriority());
        project.setStartDate(request.getStartDate());
        project.setTargetEndDate(request.getTargetEndDate());

        // Ensure the designated project lead is a member of the project
        boolean leadIsMember = project.getMembers().stream()
                .anyMatch(m -> m.getUser().getId().equals(newLead.getId()));
        if (!leadIsMember) {
            project.getMembers().add(ProjectMember.builder()
                    .project(project)
                    .user(newLead)
                    .projectRole(ROLE_PROJECT_ADMIN)
                    .assignedBy(actorEmail)
                    .build());
        }

        Project saved = projectRepository.save(project);
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        String currentUserRole = saved.getMembers().stream()
                .filter(m -> m.getUser().getId().equals(currentUserId))
                .map(ProjectMember::getProjectRole)
                .findFirst()
                .orElse(null);

        return projectMapper.toProjectDetailResponse(saved, currentUserRole, buildTicketMetrics(projectId));
    }

    @Override
    @Transactional
    public ProjectDetailResponse archiveProject(UUID projectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Project project = projectRepository.findByIdAndOrganizationIdWithDetails(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException("PRJ-001", "Project is already archived");
        }

        project.setStatus(ProjectStatus.ARCHIVED);
        Project saved = projectRepository.save(project);
        log.info("Archived project {} ({})", saved.getId(), saved.getProjectKey());

        return mapDetailForCurrentUser(saved);
    }

    @Override
    @Transactional
    public ProjectDetailResponse restoreProject(UUID projectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Project project = projectRepository.findByIdAndOrganizationIdWithDetails(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        if (project.getStatus() == ProjectStatus.ACTIVE) {
            throw new BusinessRuleException("PRJ-002", "Project is already active");
        }

        project.setStatus(ProjectStatus.ACTIVE);
        Project saved = projectRepository.save(project);
        log.info("Restored project {} ({}) to ACTIVE", saved.getId(), saved.getProjectKey());

        return mapDetailForCurrentUser(saved);
    }

    private ProjectDetailResponse mapDetailForCurrentUser(Project project) {
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        String currentUserRole = project.getMembers().stream()
                .filter(m -> m.getUser().getId().equals(currentUserId))
                .map(ProjectMember::getProjectRole)
                .findFirst()
                .orElse(null);
        return projectMapper.toProjectDetailResponse(project, currentUserRole, buildTicketMetrics(project.getId()));
    }

    private ProjectDetailResponse.TicketMetricsDto buildTicketMetrics(UUID projectId) {
        long total = ticketRepository.countByProjectId(projectId);
        long open = ticketRepository.countByProjectIdAndStatus(projectId, TicketStatus.OPEN);
        long inProgress = ticketRepository.countByProjectIdAndStatus(projectId, TicketStatus.IN_PROGRESS);
        long resolved = ticketRepository.countByProjectIdAndStatus(projectId, TicketStatus.RESOLVED);
        long closed = ticketRepository.countByProjectIdAndStatus(projectId, TicketStatus.CLOSED);

        return ProjectDetailResponse.TicketMetricsDto.builder()
                .totalTickets(total)
                .openTickets(open)
                .inProgressTickets(inProgress)
                .resolvedTickets(resolved)
                .closedTickets(closed)
                .build();
    }

    private Role resolveProjectRole(UUID orgId, String roleCodeInput) {
        String normalizedCode = roleCodeInput.trim().toUpperCase(Locale.ROOT);
        return roleRepository.findByOrganizationIdAndScopeAndRoleCode(orgId, RoleScope.PROJECT, normalizedCode)
                .or(() -> roleRepository.findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.PROJECT, normalizedCode))
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", normalizedCode));
    }

    private User resolveActiveOrgUser(UUID userId, UUID orgId) {
        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new BusinessRuleException(
                        "BR-001",
                        "Selected user does not belong to this organization"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "BR-012",
                    "Selected user must be ACTIVE to be assigned to a project");
        }
        return user;
    }

    private void validateDateRange(LocalDate startDate, LocalDate targetEndDate) {
        if (startDate != null && targetEndDate != null && targetEndDate.isBefore(startDate)) {
            throw new BusinessRuleException("PRJ-003", "Target end date cannot be earlier than start date");
        }
    }
}