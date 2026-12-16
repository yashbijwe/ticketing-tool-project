package com.sumpositive.accesscontrol.controller;

import com.sumpositive.accesscontrol.dto.request.AssignOrgRoleRequest;
import com.sumpositive.accesscontrol.dto.request.AssignProjectRoleRequest;
import com.sumpositive.accesscontrol.dto.request.UpdateRolePermissionsRequest;
import com.sumpositive.accesscontrol.dto.response.EffectivePermissionsResponse;
import com.sumpositive.accesscontrol.dto.response.RoleMatrixResponse;
import com.sumpositive.accesscontrol.service.AccessControlService;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Locale;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/access-control")
@RequiredArgsConstructor
@Tag(name = "Access Control & RBAC", description = "Dual-scope role definitions, permission matrix, and role assignments")
public class RoleController {

    private final AccessControlService accessControlService;

    @GetMapping("/roles")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve the dual-scope Organization and Project role permission matrix")
    public ResponseEntity<ApiResponse<RoleMatrixResponse>> getRoleMatrix() {
        RoleMatrixResponse matrix = accessControlService.getOrganizationRoleMatrix();
        return ResponseEntity.ok(ApiResponse.success(matrix));
    }

    @PutMapping("/roles/organization/{orgRole}/permissions")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_ROLES + "')")
    @Operation(summary = "Update customizable permission codes for an organization role")
    public ResponseEntity<ApiResponse<RoleMatrixResponse>> updateOrganizationRolePermissions(
            @PathVariable String orgRole,
            @Valid @RequestBody UpdateRolePermissionsRequest request) {
        String normalizedRoleCode = orgRole.trim().toUpperCase(Locale.ROOT);
        RoleMatrixResponse updatedMatrix = accessControlService.updateOrganizationRolePermissions(normalizedRoleCode, request);
        return ResponseEntity.ok(ApiResponse.success("Role permissions updated", updatedMatrix));
    }

    @PutMapping("/users/{userId}/organization-role")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_ROLES + "')")
    @Operation(summary = "Assign or change a user's organization-wide role")
    public ResponseEntity<ApiResponse<Void>> assignOrganizationRole(
            @PathVariable UUID userId,
            @Valid @RequestBody AssignOrgRoleRequest request) {
        accessControlService.assignOrganizationRole(userId, request);
        return ResponseEntity.ok(ApiResponse.success("Organization role assigned", null));
    }

    @PutMapping("/projects/{projectId}/members/role")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_MANAGE_MEMBERS + "')")
    @Operation(summary = "Assign or update a user's project-scoped role")
    public ResponseEntity<ApiResponse<Void>> assignProjectRole(
            @PathVariable UUID projectId,
            @Valid @RequestBody AssignProjectRoleRequest request) {
        accessControlService.assignProjectRole(projectId, request);
        return ResponseEntity.ok(ApiResponse.success("Project role assigned", null));
    }

    @DeleteMapping("/projects/{projectId}/members/{userId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_MANAGE_MEMBERS + "')")
    @Operation(summary = "Revoke a user's membership and role from a project")
    public ResponseEntity<ApiResponse<Void>> revokeProjectRole(
            @PathVariable UUID projectId,
            @PathVariable UUID userId) {
        accessControlService.revokeProjectRole(projectId, userId);
        return ResponseEntity.ok(ApiResponse.success("Project role revoked", null));
    }

    @GetMapping("/users/{userId}/effective-permissions")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Resolve effective combined permissions for a user in the organization and optional project")
    public ResponseEntity<ApiResponse<EffectivePermissionsResponse>> getEffectivePermissions(
            @PathVariable UUID userId,
            @RequestParam(required = false) UUID projectId) {
        EffectivePermissionsResponse permissions = accessControlService.getEffectivePermissions(userId, projectId);
        return ResponseEntity.ok(ApiResponse.success(permissions));
    }
}