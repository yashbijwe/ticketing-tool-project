package com.sumpositive.organization.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.organization.dto.request.AddTeamMemberRequest;
import com.sumpositive.organization.dto.request.CreateTeamRequest;
import com.sumpositive.organization.dto.response.TeamResponse;
import com.sumpositive.organization.service.TeamService;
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
@RequestMapping(AppConstants.API_V1_PREFIX + "/teams")
@RequiredArgsConstructor
@Tag(name = "Teams", description = "Working teams and team membership management")
public class TeamController {

    private final TeamService teamService;

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List working teams, optionally filtered by department or keyword")
    public ResponseEntity<ApiResponse<List<TeamResponse>>> getTeams(
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) String search) {
        List<TeamResponse> teams = teamService.getTeams(departmentId, search);
        return ResponseEntity.ok(ApiResponse.success(teams));
    }

    @GetMapping("/{teamId}")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get team details and member roster")
    public ResponseEntity<ApiResponse<TeamResponse>> getTeamById(@PathVariable UUID teamId) {
        TeamResponse team = teamService.getTeamById(teamId);
        return ResponseEntity.ok(ApiResponse.success(team));
    }

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Create a new working team inside a department")
    public ResponseEntity<ApiResponse<TeamResponse>> createTeam(
            @Valid @RequestBody CreateTeamRequest request) {
        TeamResponse created = teamService.createTeam(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Team created successfully", created));
    }

    @PutMapping("/{teamId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Update team name, description, or team lead")
    public ResponseEntity<ApiResponse<TeamResponse>> updateTeam(
            @PathVariable UUID teamId,
            @Valid @RequestBody CreateTeamRequest request) {
        TeamResponse updated = teamService.updateTeam(teamId, request);
        return ResponseEntity.ok(ApiResponse.success("Team updated successfully", updated));
    }

    @PostMapping("/{teamId}/members")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Add an active organization member to a team")
    public ResponseEntity<ApiResponse<TeamResponse>> addTeamMember(
            @PathVariable UUID teamId,
            @Valid @RequestBody AddTeamMemberRequest request) {
        TeamResponse updated = teamService.addTeamMember(teamId, request);
        return ResponseEntity.ok(ApiResponse.success("Member added to team", updated));
    }

    @DeleteMapping("/{teamId}/members/{userId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_TEAMS + "')")
    @Operation(summary = "Remove a member from a team")
    public ResponseEntity<ApiResponse<TeamResponse>> removeTeamMember(
            @PathVariable UUID teamId,
            @PathVariable UUID userId) {
        TeamResponse updated = teamService.removeTeamMember(teamId, userId);
        return ResponseEntity.ok(ApiResponse.success("Member removed from team", updated));
    }
}