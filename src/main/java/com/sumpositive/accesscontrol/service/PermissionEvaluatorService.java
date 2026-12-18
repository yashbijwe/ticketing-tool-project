package com.sumpositive.accesscontrol.service;

import java.util.Set;
import java.util.UUID;

public interface PermissionEvaluatorService {

    Set<String> resolveEffectivePermissions(UUID userId, UUID organizationId, UUID projectId);

    boolean hasOrganizationPermission(UUID userId, UUID organizationId, String permissionCode);

    boolean hasProjectPermission(UUID userId, UUID projectId, String permissionCode);

    boolean hasAssignedProjectPermission(UUID userId, UUID projectId, String permissionCode);
}