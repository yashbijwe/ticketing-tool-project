package com.sumpositive.project.service;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.exception.AccessDeniedOperationException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.dto.request.UpdateProjectMemberRoleRequest;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.mapper.ProjectMapper;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class ProjectMemberAuthorizationTest {

    private final UUID organizationId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final UUID targetUserId = UUID.randomUUID();
    private final ProjectRepository projectRepository = mock(ProjectRepository.class);
    private final ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
    private final RoleRepository roleRepository = mock(RoleRepository.class);
    private final PermissionEvaluatorService permissionEvaluator = mock(PermissionEvaluatorService.class);
    private final ProjectMemberServiceImpl service = new ProjectMemberServiceImpl(
            projectRepository,
            projectMemberRepository,
            permissionEvaluator,
            mock(UserRepository.class),
            roleRepository,
            mock(ProjectMapper.class));

    @Test
    void deniesRoleChangeWithoutProjectRoleAssignmentPermission() {
        when(permissionEvaluator.hasProjectPermission(userId, projectId, PermissionCodes.PROJECT_ASSIGN_ROLES))
                .thenReturn(false);

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            setCurrentUser(securityContext);

            assertThrows(AccessDeniedOperationException.class, () -> service.updateProjectMemberRole(
                    projectId,
                    targetUserId,
                    UpdateProjectMemberRoleRequest.builder().projectRole("PROJECT_MANAGER").build()));
        }

        verify(permissionEvaluator).hasProjectPermission(userId, projectId, PermissionCodes.PROJECT_ASSIGN_ROLES);
        verify(projectRepository, never()).findByIdAndOrganizationId(projectId, organizationId);
        verify(projectMemberRepository, never()).save(org.mockito.ArgumentMatchers.any(ProjectMember.class));
    }

    @Test
    void updatesRoleWhenProjectPermissionIsGranted() {
        Project project = Project.builder().id(projectId).status(ProjectStatus.ACTIVE).build();
        ProjectMember member = ProjectMember.builder().projectRole("DEVELOPER").build();
        Role role = Role.builder().roleCode("PROJECT_MANAGER").build();
        when(permissionEvaluator.hasProjectPermission(userId, projectId, PermissionCodes.PROJECT_ASSIGN_ROLES))
                .thenReturn(true);
        when(projectRepository.findByIdAndOrganizationId(projectId, organizationId)).thenReturn(Optional.of(project));
        when(projectMemberRepository.findByProjectIdAndUserId(projectId, targetUserId)).thenReturn(Optional.of(member));
        when(roleRepository.findByOrganizationIdAndScopeAndRoleCode(organizationId, RoleScope.PROJECT, "PROJECT_MANAGER"))
                .thenReturn(Optional.of(role));
        when(projectMemberRepository.save(member)).thenReturn(member);

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            setCurrentUser(securityContext);

            service.updateProjectMemberRole(
                    projectId,
                    targetUserId,
                    UpdateProjectMemberRoleRequest.builder().projectRole("PROJECT_MANAGER").build());
        }

        assertEquals("PROJECT_MANAGER", member.getProjectRole());
        verify(projectMemberRepository).save(member);
    }

    private void setCurrentUser(org.mockito.MockedStatic<SecurityContextUtil> securityContext) {
        securityContext.when(SecurityContextUtil::requireCurrentOrganizationId).thenReturn(organizationId);
        securityContext.when(SecurityContextUtil::requireCurrentUserId).thenReturn(userId);
    }
}
