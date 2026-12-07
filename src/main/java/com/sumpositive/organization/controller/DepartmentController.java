package com.sumpositive.organization.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.organization.dto.request.CreateDepartmentRequest;
import com.sumpositive.organization.dto.response.DepartmentResponse;
import com.sumpositive.organization.service.OrganizationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/departments")
@RequiredArgsConstructor
@Tag(name = "Departments", description = "Organization department hierarchy and department heads")
public class DepartmentController {

    private final OrganizationService organizationService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all departments in the current organization")
    public ResponseEntity<ApiResponse<List<DepartmentResponse>>> getAllDepartments(
            @RequestParam(required = false) String search) {
        List<DepartmentResponse> departments = organizationService.getDepartments(search);
        return ResponseEntity.ok(ApiResponse.success(departments));
    }

    @GetMapping("/{departmentId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get department details by ID")
    public ResponseEntity<ApiResponse<DepartmentResponse>> getDepartmentById(
            @PathVariable UUID departmentId) {
        DepartmentResponse department = organizationService.getDepartmentById(departmentId);
        return ResponseEntity.ok(ApiResponse.success(department));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Create a new department")
    public ResponseEntity<ApiResponse<DepartmentResponse>> createDepartment(
            @Valid @RequestBody CreateDepartmentRequest request) {
        DepartmentResponse created = organizationService.createDepartment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Department created successfully", created));
    }

    @PutMapping("/{departmentId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Update an existing department")
    public ResponseEntity<ApiResponse<DepartmentResponse>> updateDepartment(
            @PathVariable UUID departmentId,
            @Valid @RequestBody CreateDepartmentRequest request) {
        DepartmentResponse updated = organizationService.updateDepartment(departmentId, request);
        return ResponseEntity.ok(ApiResponse.success("Department updated successfully", updated));
    }

    @DeleteMapping("/{departmentId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Delete an empty department")
    public ResponseEntity<ApiResponse<Void>> deleteDepartment(@PathVariable UUID departmentId) {
        organizationService.deleteDepartment(departmentId);
        return ResponseEntity.ok(ApiResponse.success("Department deleted successfully", null));
    }
}