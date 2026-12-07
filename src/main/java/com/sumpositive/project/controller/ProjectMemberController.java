package com.sumpositive.project.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.project.dto.request.AddProjectMemberRequest;
import com.sumpositive.project.dto.request.UpdateProjectMemberRoleRequest;
import com.sumpositive.project.dto.response.ProjectMemberResponse;
import com.sumpositive.project.service.ProjectMemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/projects/{projectId}/members")
@RequiredArgsConstructor
@Tag(name = "Project Members", description = "Project-scoped membership and role assignments")
public class ProjectMemberController {

    private final ProjectMemberService projectMemberService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List all members assigned to a project along with their project roles")
    public ResponseEntity<ApiResponse<List<ProjectMemberResponse>>> getProjectMembers(
            @PathVariable UUID projectId) {
        List<ProjectMemberResponse> members = projectMemberService.getProjectMembers(projectId);
        return ResponseEntity.ok(ApiResponse.success(members));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_MANAGE_MEMBERS + "')")
    @Operation(summary = "Add an active organization user to the project with a project role")
    public ResponseEntity<ApiResponse<ProjectMemberResponse>> addProjectMember(
            @PathVariable UUID projectId,
            @Valid @RequestBody AddProjectMemberRequest request) {
        ProjectMemberResponse member = projectMemberService.addProjectMember(projectId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Project member added successfully", member));
    }

    @PatchMapping("/{userId}/role")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_MANAGE_MEMBERS + "')")
    @Operation(summary = "Update a member's project role (enforces BR-007 minimum one Project Admin)")
    public ResponseEntity<ApiResponse<ProjectMemberResponse>> updateProjectMemberRole(
            @PathVariable UUID projectId,
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateProjectMemberRoleRequest request) {
        ProjectMemberResponse updated = projectMemberService.updateProjectMemberRole(projectId, userId, request);
        return ResponseEntity.ok(ApiResponse.success("Project member role updated", updated));
    }

    @DeleteMapping("/{userId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.PROJECT_MANAGE_MEMBERS + "')")
    @Operation(summary = "Remove a member from the project (enforces BR-007 minimum one Project Admin)")
    public ResponseEntity<ApiResponse<Void>> removeProjectMember(
            @PathVariable UUID projectId,
            @PathVariable UUID userId) {
        projectMemberService.removeProjectMember(projectId, userId);
        return ResponseEntity.ok(ApiResponse.success("Project member removed", null));
    }
}