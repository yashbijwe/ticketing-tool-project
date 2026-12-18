package com.sumpositive.project.service;

import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.PermissionScope;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.AccessDeniedOperationException;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.dto.request.AddProjectMemberRequest;
import com.sumpositive.project.dto.request.UpdateProjectMemberRoleRequest;
import com.sumpositive.project.dto.response.ProjectMemberResponse;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.mapper.ProjectMapper;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProjectMemberServiceImpl implements ProjectMemberService {

    private static final String ROLE_PROJECT_ADMIN = "PROJECT_ADMIN";

    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final PermissionEvaluatorService permissionEvaluator;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final ProjectMapper projectMapper;

    @Override
    public List<ProjectMemberResponse> getProjectMembers(UUID projectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        UUID leadUserId = project.getLeadUser() != null ? project.getLeadUser().getId() : null;
        return projectMemberRepository.findAllByProjectIdWithUserDetails(projectId)
                .stream()
                .map(member -> projectMapper.toProjectMemberResponse(member, leadUserId))
                .toList();
    }

    @Override
    @Transactional
    public ProjectMemberResponse addProjectMember(UUID projectId, AddProjectMemberRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        requireMemberManagementPermission(projectId);
        requireRoleAssignmentPermission(projectId);
        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        ensureProjectIsActive(project);

        if (projectMemberRepository.existsByProjectIdAndUserId(projectId, request.getUserId())) {
            throw new DuplicateResourceException("ProjectMember", "userId", request.getUserId());
        }

        User targetUser = userRepository.findByIdAndOrganizationId(request.getUserId(), orgId)
                .orElseThrow(() -> new BusinessRuleException(
                        "BR-001",
                        "User does not belong to this organization"));

        if (targetUser.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "BR-012",
                    "Only ACTIVE organization members can be added to a project");
        }

        Role resolvedRole = resolveProjectRole(orgId, request.getProjectRole());
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        ProjectMember member = ProjectMember.builder()
                .project(project)
                .user(targetUser)
                .projectRole(resolvedRole.getRoleCode())
                .assignedBy(actorEmail)
                .build();

        ProjectMember saved = projectMemberRepository.save(member);
        UUID leadUserId = project.getLeadUser() != null ? project.getLeadUser().getId() : null;

        log.info("Added user {} to project {} with role {}", targetUser.getId(), projectId, resolvedRole.getRoleCode());
        return projectMapper.toProjectMemberResponse(saved, leadUserId);
    }

    @Override
    @Transactional
    public ProjectMemberResponse updateProjectMemberRole(
            UUID projectId,
            UUID userId,
            UpdateProjectMemberRoleRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
            requireRoleAssignmentPermission(projectId);
        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        ensureProjectIsActive(project);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectMember", "userId", userId));

        Role newRole = resolveProjectRole(orgId, request.getProjectRole());

        // BR-007: Enforce minimum one PROJECT_ADMIN per project
        if (ROLE_PROJECT_ADMIN.equals(member.getProjectRole())
                && !ROLE_PROJECT_ADMIN.equals(newRole.getRoleCode())) {
            long adminCount = projectMemberRepository.countByProjectIdAndProjectRole(
                    projectId, ROLE_PROJECT_ADMIN);
            if (adminCount <= 1) {
                throw new BusinessRuleException(
                        "BR-007",
                        "Project must retain at least one Project Admin");
            }
        }

        member.setProjectRole(newRole.getRoleCode());
        member.setAssignedBy(SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR));

        ProjectMember saved = projectMemberRepository.save(member);
        UUID leadUserId = project.getLeadUser() != null ? project.getLeadUser().getId() : null;

        log.info("Updated project role for user {} in project {} to {}", userId, projectId, newRole.getRoleCode());
        return projectMapper.toProjectMemberResponse(saved, leadUserId);
    }

    @Override
    @Transactional
    public void removeProjectMember(UUID projectId, UUID userId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        requireMemberManagementPermission(projectId);
        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        ensureProjectIsActive(project);

        ProjectMember member = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectMember", "userId", userId));

        // BR-007: Project lead cannot be removed while still designated as project lead
        if (project.getLeadUser() != null && project.getLeadUser().getId().equals(userId)) {
            throw new BusinessRuleException(
                    "BR-007",
                    "Cannot remove the current Project Lead from project members; reassign Project Lead first");
        }

        // BR-007: Enforce minimum one PROJECT_ADMIN per project
        if (ROLE_PROJECT_ADMIN.equals(member.getProjectRole())) {
            long adminCount = projectMemberRepository.countByProjectIdAndProjectRole(
                    projectId, ROLE_PROJECT_ADMIN);
            if (adminCount <= 1) {
                throw new BusinessRuleException(
                        "BR-007",
                        "Cannot remove the last Project Admin from the project");
            }
        }

        projectMemberRepository.delete(member);
        log.info("Removed user {} from project {}", userId, projectId);
    }

    private void requireMemberManagementPermission(UUID projectId) {
        UUID userId = SecurityContextUtil.requireCurrentUserId();
        if (!permissionEvaluator.hasProjectPermission(userId, projectId, PermissionCodes.PROJECT_MANAGE_MEMBERS)) {
            throw new AccessDeniedOperationException(
                    "You do not have permission to manage members for this project",
                    PermissionScope.PROJECT,
                    PermissionCodes.PROJECT_MANAGE_MEMBERS);
        }
    }

    private void requireRoleAssignmentPermission(UUID projectId) {
        UUID userId = SecurityContextUtil.requireCurrentUserId();
        if (!permissionEvaluator.hasProjectPermission(userId, projectId, PermissionCodes.PROJECT_ASSIGN_ROLES)) {
            throw new AccessDeniedOperationException(
                    "You do not have permission to assign roles for this project",
                    PermissionScope.PROJECT,
                    PermissionCodes.PROJECT_ASSIGN_ROLES);
        }
    }

    private Role resolveProjectRole(UUID orgId, String roleCodeInput) {
        String normalizedCode = roleCodeInput.trim().toUpperCase(Locale.ROOT);
        return roleRepository.findByOrganizationIdAndScopeAndRoleCode(orgId, RoleScope.PROJECT, normalizedCode)
                .or(() -> roleRepository.findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.PROJECT, normalizedCode))
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", normalizedCode));
    }

    private void ensureProjectIsActive(Project project) {
        if (project.getStatus() == ProjectStatus.ARCHIVED) {
            throw new BusinessRuleException(
                    "PRJ-004",
                    "Cannot modify membership on an archived project");
        }
    }
}