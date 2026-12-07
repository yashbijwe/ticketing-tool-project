package com.sumpositive.project.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.project.dto.request.CreateProjectRequest;
import com.sumpositive.project.dto.request.UpdateProjectRequest;
import com.sumpositive.project.dto.response.ProjectDetailResponse;
import com.sumpositive.project.dto.response.ProjectCardResponse;
import com.sumpositive.project.service.ProjectService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/projects")
@RequiredArgsConstructor
@Tag(name = "Projects", description = "Organization project creation, configuration, and lifecycle management")
public class ProjectController {

    private final ProjectService projectService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List projects accessible in the current organization with optional filters")
    public ResponseEntity<ApiResponse<PagedResponse<ProjectCardResponse>>> getProjects(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) ProjectStatus status,
            @RequestParam(required = false) UUID departmentId,
            @PageableDefault(size = AppConstants.DEFAULT_PAGE_SIZE, sort = "name", direction = Sort.Direction.ASC)
            Pageable pageable) {
        PagedResponse<ProjectCardResponse> projects = projectService.getProjects(search, status, departmentId, pageable);
        return ResponseEntity.ok(ApiResponse.success(projects));
    }

    @GetMapping("/{projectId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Retrieve full project overview, lead, members summary, and ticket metrics")
    public ResponseEntity<ApiResponse<ProjectDetailResponse>> getProjectById(@PathVariable UUID projectId) {
        ProjectDetailResponse project = projectService.getProjectById(projectId);
        return ResponseEntity.ok(ApiResponse.success(project));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_CREATE_PROJECT + "')")
    @Operation(summary = "Create a new project with a unique organization project key and initial Project Admin")
    public ResponseEntity<ApiResponse<ProjectDetailResponse>> createProject(
            @Valid @RequestBody CreateProjectRequest request) {
        ProjectDetailResponse created = projectService.createProject(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Project created successfully", created));
    }

    @PutMapping("/{projectId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_EDIT_SETTINGS + "')")
    @Operation(summary = "Update project metadata, lead, department, or default priority")
    public ResponseEntity<ApiResponse<ProjectDetailResponse>> updateProject(
            @PathVariable UUID projectId,
            @Valid @RequestBody UpdateProjectRequest request) {
        ProjectDetailResponse updated = projectService.updateProject(projectId, request);
        return ResponseEntity.ok(ApiResponse.success("Project updated successfully", updated));
    }

    @PatchMapping("/{projectId}/archive")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_EDIT_SETTINGS + "')")
    @Operation(summary = "Archive an active project")
    public ResponseEntity<ApiResponse<ProjectDetailResponse>> archiveProject(@PathVariable UUID projectId) {
        ProjectDetailResponse archived = projectService.archiveProject(projectId);
        return ResponseEntity.ok(ApiResponse.success("Project archived successfully", archived));
    }

    @PatchMapping("/{projectId}/restore")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_EDIT_SETTINGS + "')")
    @Operation(summary = "Restore an archived project back to ACTIVE status")
    public ResponseEntity<ApiResponse<ProjectDetailResponse>> restoreProject(@PathVariable UUID projectId) {
        ProjectDetailResponse restored = projectService.restoreProject(projectId);
        return ResponseEntity.ok(ApiResponse.success("Project restored successfully", restored));
    }
}