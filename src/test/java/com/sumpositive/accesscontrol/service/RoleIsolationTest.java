package com.sumpositive.accesscontrol.service;

import com.sumpositive.accesscontrol.dto.request.UpdateRolePermissionsRequest;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.RolePermission;
import com.sumpositive.accesscontrol.repository.*;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class RoleIsolationTest {
    @Test
    void clearingLastGrantCreatesOrganizationOverrideWithoutEditingSharedRole() {
        var roles = mock(RoleRepository.class);
        var users = mock(UserRepository.class);
        var assignments = mock(UserOrgRoleRepository.class);
        var service = new AccessControlServiceImpl(
                roles,
                mock(PermissionRepository.class),
                assignments,
                users,
                null,
                null,
                mock(PermissionEvaluatorService.class));
        var org = UUID.randomUUID();
        var actor = UUID.randomUUID();
        var organization = mock(Organization.class);
        var user = mock(User.class);
        when(user.getOrganization()).thenReturn(organization);
        when(users.findByIdAndOrganizationId(actor, org)).thenReturn(Optional.of(user));
        var shared = Role.builder().roleCode("ORGANIZATION_MEMBER").scope(RoleScope.ORGANIZATION).build();
        shared.getRolePermissions().add(new RolePermission());
        when(roles.findByScopeAndRoleCodeAndOrganizationWithPermissions(RoleScope.ORGANIZATION, "ORGANIZATION_MEMBER", org))
                .thenReturn(Optional.of(shared));
        when(roles.saveAndFlush(any(Role.class))).thenAnswer(call -> call.getArgument(0));
        try (var context = mockStatic(SecurityContextUtil.class)) {
            context.when(SecurityContextUtil::requireCurrentOrganizationId).thenReturn(org);
            context.when(SecurityContextUtil::requireCurrentUserId).thenReturn(actor);
            service.updateOrganizationRolePermissions("ORGANIZATION_MEMBER", new UpdateRolePermissionsRequest(Set.of()));
        }
        verify(assignments).replaceSharedRole(eq(org), same(shared), argThat(local ->
                local.getOrganization() == organization && local.getRolePermissions().isEmpty()));
        assertEquals(1, shared.getRolePermissions().size());
    }
}
