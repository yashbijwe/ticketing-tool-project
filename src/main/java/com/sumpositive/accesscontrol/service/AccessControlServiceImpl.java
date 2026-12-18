package com.sumpositive.accesscontrol.service;

import com.sumpositive.accesscontrol.dto.request.AssignOrgRoleRequest;
import com.sumpositive.accesscontrol.dto.request.AssignProjectRoleRequest;
import com.sumpositive.accesscontrol.dto.request.UpdateRolePermissionsRequest;
import com.sumpositive.accesscontrol.dto.response.EffectivePermissionsResponse;
import com.sumpositive.accesscontrol.dto.response.RoleMatrixResponse;
import com.sumpositive.accesscontrol.entity.Permission;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.RolePermission;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.PermissionRepository;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.PermissionScope;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.exception.AccessDeniedOperationException;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AccessControlServiceImpl implements AccessControlService {

    private static final String ROLE_PROJECT_ADMIN = "PROJECT_ADMIN";

    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final PermissionEvaluatorService permissionEvaluator;

    @Override
    public RoleMatrixResponse getOrganizationRoleMatrix() {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        List<Permission> allPermissions = permissionRepository.findAllByOrderByCategoryAscCodeAsc();

        List<RoleMatrixResponse.PermissionCatalogItemDto> catalogDtos = allPermissions.stream()
                .filter(p -> p.getApplicableScope() != RoleScope.PLATFORM)
                .map(p -> RoleMatrixResponse.PermissionCatalogItemDto.builder()
                        .id(p.getId())
                        .code(p.getCode())
                        .name(p.getLabel())
                        .description(p.getDescription())
                        .module(p.getCategory())
                        .build())
                .toList();

        List<Role> orgRoles = roleRepository.findAllByScopeAndOrganizationWithPermissions(
                RoleScope.ORGANIZATION, orgId);

        List<RoleMatrixResponse.RoleEntryDto> roleDtos = orgRoles.stream()
                .map(role -> {
                    Set<String> grantedCodes = role.getRolePermissions().stream()
                            .map(rp -> rp.getPermission().getCode())
                            .collect(Collectors.toCollection(LinkedHashSet::new));

                    return RoleMatrixResponse.RoleEntryDto.builder()
                            .roleId(role.getId())
                            .roleCode(role.getRoleCode())
                            .roleName(role.getDisplayName())
                            .description(role.getDescription())
                            .systemDefault(role.isSystemDefined())
                            .grantedPermissionCodes(grantedCodes)
                            .build();
                })
                .toList();

        return RoleMatrixResponse.builder()
                .organizationId(orgId)
                .availablePermissions(catalogDtos)
                .roles(roleDtos)
                .build();
    }

    @Override
    @Transactional
    public RoleMatrixResponse updateOrganizationRolePermissions(
            String orgRole,
            UpdateRolePermissionsRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String normalizedRoleCode = orgRole == null ? "" : orgRole.trim().toUpperCase(Locale.ROOT);

        if (OrgRoleType.ORG_ADMIN.name().equals(normalizedRoleCode)) {
            throw new BusinessRuleException(
                    "RBAC-001",
                    "ORG_ADMIN retains full organization privileges and cannot be restricted");
        }

        Role role = roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                        RoleScope.ORGANIZATION, normalizedRoleCode, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", normalizedRoleCode));

        Set<String> normalizedCodes = request.getPermissions().stream()
                .map(code -> code.trim().toUpperCase(Locale.ROOT))
                .collect(Collectors.toCollection(LinkedHashSet::new));

        List<Permission> matchedPermissions = permissionRepository.findAllByCodeIn(normalizedCodes);
        if (matchedPermissions.size() != normalizedCodes.size()) {
            Set<String> foundCodes = matchedPermissions.stream()
                    .map(Permission::getCode)
                    .collect(Collectors.toSet());
            Set<String> invalidCodes = normalizedCodes.stream()
                    .filter(code -> !foundCodes.contains(code))
                    .collect(Collectors.toSet());
            throw new BusinessRuleException("RBAC-002", "Unknown permission code(s): " + invalidCodes);
        }

        boolean containsPlatformScope = matchedPermissions.stream()
                .anyMatch(p -> p.getApplicableScope() == RoleScope.PLATFORM);
        if (containsPlatformScope) {
            throw new BusinessRuleException(
                    "RBAC-003",
                    "Platform-level permissions cannot be assigned to organization roles");
        }

        // Never edit the global role shared by other organizations.
        if (role.getOrganization() == null) {
            Role shared = role;
            var actor = userRepository.findByIdAndOrganizationId(SecurityContextUtil.requireCurrentUserId(), orgId)
                    .orElseThrow(() -> new BusinessRuleException("RBAC-004", "Organization user required"));
            role = roleRepository.saveAndFlush(Role.builder()
                    .organization(actor.getOrganization()).scope(RoleScope.ORGANIZATION)
                    .roleCode(shared.getRoleCode()).displayName(shared.getDisplayName())
                    .description(shared.getDescription()).systemDefined(false).build());
            userOrgRoleRepository.replaceSharedRole(orgId, shared, role);
        }
        role.getRolePermissions().clear();
        roleRepository.saveAndFlush(role);

        for (Permission permission : matchedPermissions) {
            role.getRolePermissions().add(RolePermission.builder()
                    .role(role)
                    .permission(permission)
                    .build());
        }

        roleRepository.save(role);
        log.info("Updated permissions for role {} in organization {} ({} permissions granted)",
                normalizedRoleCode, orgId, matchedPermissions.size());

        return getOrganizationRoleMatrix();
    }

    @Override
    @Transactional
    public void assignOrganizationRole(UUID userId, AssignOrgRoleRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        User targetUser = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Role targetRole = roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                        RoleScope.ORGANIZATION, request.getOrgRole().name(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", request.getOrgRole().name()));

        Optional<UserOrgRole> existingAssignment = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(orgId, userId);

        if (targetUser.getId().equals(currentUserId)
                && existingAssignment.isPresent()
                && OrgRoleType.ORG_ADMIN.name().equals(existingAssignment.get().getRole().getRoleCode())
                && request.getOrgRole() != OrgRoleType.ORG_ADMIN) {
            throw new BusinessRuleException(
                    "RBAC-004",
                    "You cannot downgrade your own ORG_ADMIN role");
        }

        UserOrgRole assignment = existingAssignment.orElseGet(() -> UserOrgRole.builder()
                .user(targetUser)
                .organization(targetUser.getOrganization())
                .build());
        assignment.setRole(targetRole);
        assignment.setAssignedBy(actorEmail);
        userOrgRoleRepository.save(assignment);

        log.info("Assigned organization role {} to user {} in organization {}",
                request.getOrgRole(), targetUser.getEmail(), orgId);
    }

    @Override
    @Transactional
    public void assignProjectRole(UUID projectId, AssignProjectRoleRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        requireProjectPermission(projectId, PermissionCodes.PROJECT_ASSIGN_ROLES);
        String actorEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        User memberUser = userRepository.findByIdAndOrganizationId(request.getUserId(), orgId)
                .orElseThrow(() -> new BusinessRuleException(
                        "BR-001", "User does not belong to this organization"));

        Role resolvedRole = resolveProjectRole(orgId, request.getProjectRole());

        ProjectMember membership = projectMemberRepository
                .findByProjectIdAndUserId(projectId, request.getUserId())
                .orElseGet(() -> ProjectMember.builder()
                        .project(project)
                        .user(memberUser)
                        .build());

        membership.setProjectRole(resolvedRole.getRoleCode());
        membership.setAssignedBy(actorEmail);
        projectMemberRepository.save(membership);
        log.info("Assigned project role {} to user {} on project {}",
                resolvedRole.getRoleCode(), memberUser.getEmail(), project.getProjectKey());
    }

    @Override
    @Transactional
    public void revokeProjectRole(UUID projectId, UUID userId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        requireProjectPermission(projectId, PermissionCodes.PROJECT_MANAGE_MEMBERS);

        Project project = projectRepository.findByIdAndOrganizationId(projectId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Project", "id", projectId));

        ProjectMember membership = projectMemberRepository.findByProjectIdAndUserId(projectId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("ProjectMember", "userId", userId));

        if (ROLE_PROJECT_ADMIN.equals(membership.getProjectRole())) {
            throw new BusinessRuleException(
                    "BR-007", "Cannot revoke membership of a project admin; reassign role first");
        }

        projectMemberRepository.delete(membership);
        log.info("Revoked project role for user {} on project {}", userId, project.getProjectKey());
    }

    private void requireProjectPermission(UUID projectId, String permissionCode) {
        UUID userId = SecurityContextUtil.requireCurrentUserId();
        if (!permissionEvaluator.hasProjectPermission(userId, projectId, permissionCode)) {
            throw new AccessDeniedOperationException(
                    "You do not have permission to perform this action for this project",
                    PermissionScope.PROJECT,
                    permissionCode);
        }
    }

    @Override
    public EffectivePermissionsResponse getEffectivePermissions(UUID userId, UUID projectId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        OrgRoleType orgRoleType = null;
        Set<String> orgPermissions = new LinkedHashSet<>();

        Optional<UserOrgRole> orgAssignment = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(orgId, userId);
        if (orgAssignment.isPresent()) {
            Role role = orgAssignment.get().getRole();
            orgRoleType = OrgRoleType.valueOf(role.getRoleCode());
            role.getRolePermissions().forEach(rp ->
                    orgPermissions.add(rp.getPermission().getCode()));
        }

        boolean isPlatformAdmin = orgRoleType == OrgRoleType.PLATFORM_ADMIN
                || orgPermissions.contains(PermissionCodes.PLATFORM_ONBOARD_ORG);

        List<ProjectMember> memberships = projectMemberRepository.findAllByUserIdWithProject(userId);
        Map<UUID, EffectivePermissionsResponse.ProjectRoleSummaryDto> projectRolesMap = new LinkedHashMap<>();

        for (ProjectMember pm : memberships) {
            Project project = pm.getProject();
            if (!project.getOrganization().getId().equals(orgId)) {
                continue;
            }
            if (projectId != null && !project.getId().equals(projectId)) {
                continue;
            }
            Set<String> projectPerms = resolveDefaultProjectPermissions(orgId, pm.getProjectRole());
            projectRolesMap.put(project.getId(), EffectivePermissionsResponse.ProjectRoleSummaryDto.builder()
                    .projectId(project.getId())
                    .projectKey(project.getProjectKey())
                    .projectName(project.getName())
                    .projectRole(pm.getProjectRole())
                    .effectiveProjectPermissions(projectPerms)
                    .build());
        }

        return EffectivePermissionsResponse.builder()
                .userId(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .organizationId(orgId)
                .platformSuperAdmin(isPlatformAdmin)
                .organizationRole(orgRoleType)
                .organizationPermissions(orgPermissions)
                .projectRoles(projectRolesMap)
                .build();
    }

    private Role resolveProjectRole(UUID orgId, String roleCodeInput) {
        String normalizedCode = roleCodeInput.trim().toUpperCase(Locale.ROOT);
        return roleRepository.findByOrganizationIdAndScopeAndRoleCode(orgId, RoleScope.PROJECT, normalizedCode)
                .or(() -> roleRepository.findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.PROJECT, normalizedCode))
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", normalizedCode));
    }

    private Set<String> resolveDefaultProjectPermissions(UUID orgId, String projectRoleCode) {
        if (projectRoleCode == null) {
            return Set.of();
        }
        String normalizedCode = projectRoleCode.trim().toUpperCase(Locale.ROOT);
        return roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                        RoleScope.PROJECT, normalizedCode, orgId)
                .<Set<String>>map(role -> role.getRolePermissions().stream()
                        .map(rp -> rp.getPermission().getCode())
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .orElseGet(() -> fallbackProjectPermissions(normalizedCode));
    }

    private Set<String> fallbackProjectPermissions(String roleCode) {
        return switch (roleCode) {
            case "PROJECT_ADMIN", "PROJECT_MANAGER" -> Set.of(
                    PermissionCodes.PROJECT_VIEW,
                    PermissionCodes.PROJECT_EDIT_SETTINGS,
                    PermissionCodes.PROJECT_MANAGE_MEMBERS,
                    PermissionCodes.PROJECT_ASSIGN_ROLES,
                    PermissionCodes.TICKET_VIEW,
                    PermissionCodes.TICKET_CREATE,
                    PermissionCodes.TICKET_EDIT,
                    PermissionCodes.TICKET_DELETE,
                    PermissionCodes.TICKET_ASSIGN,
                    PermissionCodes.TICKET_CHANGE_STATUS
            );
            case "SCRUM_MASTER", "PRODUCT_OWNER", "TECHNICAL_LEAD", "RELEASE_MANAGER" -> Set.of(
                    PermissionCodes.PROJECT_VIEW,
                    PermissionCodes.TICKET_VIEW,
                    PermissionCodes.TICKET_CREATE,
                    PermissionCodes.TICKET_EDIT,
                    PermissionCodes.TICKET_ASSIGN,
                    PermissionCodes.TICKET_CHANGE_STATUS,
                    PermissionCodes.TICKET_REVIEW
            );
            case "BUSINESS_ANALYST", "DEVELOPER", "QA_ENGINEER", "DEVOPS_ENGINEER", "UI_UX_DESIGNER" -> Set.of(
                    PermissionCodes.PROJECT_VIEW,
                    PermissionCodes.TICKET_VIEW,
                    PermissionCodes.TICKET_CREATE,
                    PermissionCodes.TICKET_EDIT,
                    PermissionCodes.TICKET_ASSIGN,
                    PermissionCodes.TICKET_CHANGE_STATUS,
                    PermissionCodes.TICKET_QA_VERIFY
            );
            default -> Set.of(
                    PermissionCodes.PROJECT_VIEW,
                    PermissionCodes.TICKET_VIEW
            );
        };
    }
}