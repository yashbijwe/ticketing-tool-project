package com.sumpositive.accesscontrol.service;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.sumpositive.accesscontrol.entity.Permission;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.RolePermission;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;

class PermissionEvaluatorServiceImplTest {

    private final UUID userId = UUID.randomUUID();
    private final UUID organizationId = UUID.randomUUID();
    private final UserRepository userRepository = mock(UserRepository.class);
    private final UserOrgRoleRepository userOrgRoleRepository = mock(UserOrgRoleRepository.class);
    private final ProjectRepository projectRepository = mock(ProjectRepository.class);
    private final ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PermissionEvaluatorServiceImpl evaluator = new PermissionEvaluatorServiceImpl(
            userRepository,
            projectRepository,
            roleRepository,
            userOrgRoleRepository,
            projectMemberRepository);

    @BeforeEach
    void setUpActiveOrganizationUser() {
        when(userRepository.findByIdAndOrganizationId(userId, organizationId))
                .thenReturn(Optional.of(User.builder().status(UserStatus.ACTIVE).build()));
    }

    @Test
    void defaultProjectManagerCannotCreateOrganizationProjects() {
        setOrganizationRole("PROJECT_MANAGER", false);

        assertFalse(evaluator.hasOrganizationPermission(userId, organizationId, PermissionCodes.ORG_CREATE_PROJECT));
    }

    @Test
    void explicitProjectCreationGrantAuthorizesAnOrganizationUser() {
        setOrganizationRole("IT_SUPPORT_AGENT", true);

        assertTrue(evaluator.hasOrganizationPermission(userId, organizationId, PermissionCodes.ORG_CREATE_PROJECT));
    }

    @Test
    void organizationAdminCanCreateOrganizationProjectsByDefault() {
        setOrganizationRole("ORG_ADMIN", false);

        assertTrue(evaluator.hasOrganizationPermission(userId, organizationId, PermissionCodes.ORG_CREATE_PROJECT));
    }

    @Test
    void organizationRoleProjectPermissionAppliesToItsProjectMembers() {
        UUID projectId = UUID.randomUUID();
        Project project = Project.builder().id(projectId)
                .organization(Organization.builder().id(organizationId).build()).build();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId))
                .thenReturn(Optional.of(ProjectMember.builder().projectRole("VIEWER").build()));
        setOrganizationRole("ORGANIZATION_MEMBER", false, PermissionCodes.TICKET_CREATE);

        assertTrue(evaluator.hasProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));
    }

    @Test
    void organizationRoleProjectPermissionDoesNotGrantAccessWithoutProjectMembership() {
        UUID projectId = UUID.randomUUID();
        Project project = Project.builder().id(projectId)
                .organization(Organization.builder().id(organizationId).build()).build();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId))
                .thenReturn(Optional.empty());
        setOrganizationRole("ORGANIZATION_MEMBER", false, PermissionCodes.TICKET_CREATE);

        assertFalse(evaluator.hasProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));
    }

    @Test
    void assignedProjectRoleCanCreateTicketsWhenItsRoleHasTheGrant() {
        UUID projectId = UUID.randomUUID();
        Project project = Project.builder().id(projectId)
                .organization(Organization.builder().id(organizationId).build()).build();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByIdAndOrganizationId(userId, organizationId))
                .thenReturn(Optional.of(User.builder().status(UserStatus.ACTIVE).build()));
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId))
                .thenReturn(Optional.of(ProjectMember.builder().projectRole("DEVELOPER").build()));
        when(roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                RoleScope.PROJECT, "DEVELOPER", organizationId))
                .thenReturn(Optional.of(roleWithPermission("DEVELOPER", PermissionCodes.TICKET_CREATE)));

        assertTrue(evaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));
    }

    @Test
    void organizationProjectGrantAppliesToMembersButDoesNotReplaceProjectMembership() {
        UUID projectId = UUID.randomUUID();
        Project project = Project.builder().id(projectId)
                .organization(Organization.builder().id(organizationId).build()).build();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(userRepository.findByIdAndOrganizationId(userId, organizationId))
                .thenReturn(Optional.of(User.builder().status(UserStatus.ACTIVE).build()));
        setOrganizationRole("ORGANIZATION_MEMBER", false, PermissionCodes.TICKET_CREATE);
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId))
                .thenReturn(Optional.empty());

        assertFalse(evaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));

        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId))
                .thenReturn(Optional.of(ProjectMember.builder().projectRole("DEVELOPER").build()));
        when(roleRepository.findByScopeAndRoleCodeAndOrganizationWithPermissions(
                RoleScope.PROJECT, "DEVELOPER", organizationId))
                .thenReturn(Optional.of(Role.builder().roleCode("DEVELOPER").build()));

        assertTrue(evaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));
    }

    @Test
    void organizationRoleGrantDoesNotAuthorizeProjectActionsWithoutMembership() {
        UUID projectId = UUID.randomUUID();
        Project project = Project.builder().id(projectId)
                .organization(Organization.builder().id(organizationId).build()).build();
        when(projectRepository.findById(projectId)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, userId)).thenReturn(Optional.empty());
        setOrganizationRole("ORGANIZATION_MEMBER", false, PermissionCodes.TICKET_CREATE);

        assertFalse(evaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE));
    }

    private void setOrganizationRole(String roleCode, boolean grantProjectCreation) {
        setOrganizationRole(roleCode, grantProjectCreation,
                grantProjectCreation ? PermissionCodes.ORG_CREATE_PROJECT : null);
    }

    private void setOrganizationRole(String roleCode, boolean grantProjectCreation, String additionalGrant) {
        Role role = Role.builder().roleCode(roleCode).build();
        if (grantProjectCreation) {
            role.getRolePermissions().add(RolePermission.builder()
                    .permission(Permission.builder().code(PermissionCodes.ORG_CREATE_PROJECT).build())
                    .build());
        }
        if (additionalGrant != null) {
            role.getRolePermissions().add(RolePermission.builder()
                    .permission(Permission.builder().code(additionalGrant).build())
                    .build());
        }
        when(userOrgRoleRepository.findByOrganizationIdAndUserIdWithPermissions(organizationId, userId))
                .thenReturn(Optional.of(UserOrgRole.builder().role(role).build()));
    }

    private Role roleWithPermission(String roleCode, String permissionCode) {
        Role role = Role.builder().roleCode(roleCode).build();
        role.getRolePermissions().add(RolePermission.builder()
                .permission(Permission.builder().code(permissionCode).build())
                .build());
        return role;
    }
}
