package com.sumpositive.platform.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.platform.dto.request.OnboardOrganizationRequest;
import com.sumpositive.platform.dto.request.UpdatePlatformDefaultsRequest;
import com.sumpositive.platform.dto.response.PlatformAuditSummaryResponse;
import com.sumpositive.platform.dto.response.PlatformTemplateResponse;
import com.sumpositive.platform.service.PlatformService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/platform")
@RequiredArgsConstructor
@Tag(name = "Platform Administration", description = "Platform-level defaults, project templates, and organization onboarding")
public class PlatformController {

    private final PlatformService platformService;

    @PostMapping("/organizations")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PLATFORM_ONBOARD_ORG + "')")
    @Operation(summary = "Onboard a new organization workspace with initial Organization Admin")
    public ResponseEntity<ApiResponse<UUID>> onboardOrganization(
            @Valid @RequestBody OnboardOrganizationRequest request) {
        UUID organizationId = platformService.onboardOrganization(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Organization onboarded successfully", organizationId));
    }

    @GetMapping("/templates")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve reusable project templates and default role sets")
    public ResponseEntity<ApiResponse<List<PlatformTemplateResponse>>> getProjectTemplates() {
        List<PlatformTemplateResponse> templates = platformService.getAllProjectTemplates();
        return ResponseEntity.ok(ApiResponse.success(templates));
    }

    @GetMapping("/templates/{templateCode}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get a specific project template by code (e.g., SOFTWARE_DEVELOPMENT)")
    public ResponseEntity<ApiResponse<PlatformTemplateResponse>> getProjectTemplateByCode(
            @PathVariable String templateCode) {
        PlatformTemplateResponse template = platformService.getProjectTemplateByCode(templateCode);
        return ResponseEntity.ok(ApiResponse.success(template));
    }

    @PutMapping("/defaults")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PLATFORM_MANAGE_DEFAULTS + "')")
    @Operation(summary = "Update platform-wide default settings (prefixes, max attachment size, SLA hours)")
    public ResponseEntity<ApiResponse<Void>> updatePlatformDefaults(
            @Valid @RequestBody UpdatePlatformDefaultsRequest request) {
        platformService.updatePlatformDefaults(request);
        return ResponseEntity.ok(ApiResponse.success("Platform defaults updated", null));
    }

    @GetMapping("/audit-summary")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PLATFORM_VIEW_AUDIT + "')")
    @Operation(summary = "View authorized platform-wide audit and onboarding summary")
    public ResponseEntity<ApiResponse<PlatformAuditSummaryResponse>> getPlatformAuditSummary() {
        PlatformAuditSummaryResponse summary = platformService.getPlatformAuditSummary();
        return ResponseEntity.ok(ApiResponse.success(summary));
    }
}