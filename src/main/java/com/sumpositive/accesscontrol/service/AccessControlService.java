package com.sumpositive.accesscontrol.service;

import com.sumpositive.accesscontrol.dto.request.AssignOrgRoleRequest;
import com.sumpositive.accesscontrol.dto.request.AssignProjectRoleRequest;
import com.sumpositive.accesscontrol.dto.request.UpdateRolePermissionsRequest;
import com.sumpositive.accesscontrol.dto.response.EffectivePermissionsResponse;
import com.sumpositive.accesscontrol.dto.response.RoleMatrixResponse;
import com.sumpositive.common.enums.OrgRoleType;

import java.util.UUID;

public interface AccessControlService {

    RoleMatrixResponse getOrganizationRoleMatrix();

    RoleMatrixResponse updateOrganizationRolePermissions(OrgRoleType orgRole, UpdateRolePermissionsRequest request);

    void assignOrganizationRole(UUID userId, AssignOrgRoleRequest request);

    void assignProjectRole(UUID projectId, AssignProjectRoleRequest request);

    void revokeProjectRole(UUID projectId, UUID userId);

    EffectivePermissionsResponse getEffectivePermissions(UUID userId, UUID projectId);
}