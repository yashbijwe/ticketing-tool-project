package com.sumpositive.organization.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.organization.dto.request.UpdateOrgSettingsRequest;
import com.sumpositive.organization.dto.request.UpdateOrganizationRequest;
import com.sumpositive.organization.dto.response.OrganizationDetailResponse;
import com.sumpositive.organization.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/organization")
@RequiredArgsConstructor
@Tag(name = "Organization", description = "Organization profile and workspace configuration")
public class OrganizationController {

    private final OrganizationService organizationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current user's organization profile and workspace settings")
    public ResponseEntity<ApiResponse<OrganizationDetailResponse>> getCurrentOrganization() {
        OrganizationDetailResponse response = organizationService.getCurrentOrganization();
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @PatchMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_EDIT_SETTINGS + "')")
    @Operation(summary = "Update organization profile details (name, description, logo)")
    public ResponseEntity<ApiResponse<OrganizationDetailResponse>> updateOrganizationProfile(
            @Valid @RequestBody UpdateOrganizationRequest request) {
        OrganizationDetailResponse updated = organizationService.updateOrganizationProfile(request);
        return ResponseEntity.ok(ApiResponse.success("Organization profile updated", updated));
    }

    @PutMapping("/settings")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_EDIT_SETTINGS + "')")
    @Operation(summary = "Update workspace settings (prefixes, attachment limit, SSO, notifications)")
    public ResponseEntity<ApiResponse<OrganizationDetailResponse>> updateOrganizationSettings(
            @Valid @RequestBody UpdateOrgSettingsRequest request) {
        OrganizationDetailResponse updated = organizationService.updateOrganizationSettings(request);
        return ResponseEntity.ok(ApiResponse.success("Organization settings updated", updated));
    }
}