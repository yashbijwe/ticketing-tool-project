package com.sumpositive.user.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.user.dto.request.ChangeUserStatusRequest;
import com.sumpositive.user.dto.request.UpdateUserProfileRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.dto.response.UserDirectoryStatsResponse;
import com.sumpositive.user.dto.response.UserSummaryResponse;
import com.sumpositive.user.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/users")
@RequiredArgsConstructor
@Tag(name = "Users", description = "Organization user directory, profiles, activation, and deactivation")
public class UserController {

    private final UserService userService;

    @GetMapping("/me")
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "Get current authenticated user's profile and memberships")
    public ResponseEntity<ApiResponse<UserDetailResponse>> getCurrentUserProfile() {
        UserDetailResponse profile = userService.getCurrentUserProfile();
        return ResponseEntity.ok(ApiResponse.success(profile));
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Get user directory KPI counts (Active, Pending invites, Deactivated, Org admins)")
    public ResponseEntity<ApiResponse<UserDirectoryStatsResponse>> getDirectoryStats() {
        UserDirectoryStatsResponse stats = userService.getDirectoryStats();
        return ResponseEntity.ok(ApiResponse.success(stats));
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    @Operation(summary = "List and filter organization users by keyword, department, role, or status")
    public ResponseEntity<ApiResponse<PagedResponse<UserSummaryResponse>>> getUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) UUID departmentId,
            @RequestParam(required = false) OrgRoleType role,
            @RequestParam(required = false) UserStatus status,
            @PageableDefault(size = AppConstants.DEFAULT_PAGE_SIZE, sort = "fullName", direction = Sort.Direction.ASC)
            Pageable pageable) {
        PagedResponse<UserSummaryResponse> users = userService.getUsers(search, departmentId, role, status, pageable);
        return ResponseEntity.ok(ApiResponse.success(users));
    }

    @GetMapping("/{userId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "View detailed user record including organization and project memberships")
    public ResponseEntity<ApiResponse<UserDetailResponse>> getUserById(@PathVariable UUID userId) {
        UserDetailResponse user = userService.getUserById(userId);
        return ResponseEntity.ok(ApiResponse.success(user));
    }

    @PutMapping("/{userId}")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Update user profile details and department assignment")
    public ResponseEntity<ApiResponse<UserDetailResponse>> updateUserProfile(
            @PathVariable UUID userId,
            @Valid @RequestBody UpdateUserProfileRequest request) {
        UserDetailResponse updated = userService.updateUserProfile(userId, request);
        return ResponseEntity.ok(ApiResponse.success("User profile updated", updated));
    }

    @PatchMapping("/{userId}/status")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Activate or deactivate a user's organization access")
    public ResponseEntity<ApiResponse<UserDetailResponse>> changeUserStatus(
            @PathVariable UUID userId,
            @Valid @RequestBody ChangeUserStatusRequest request) {
        UserDetailResponse updated = userService.changeUserStatus(userId, request);
        return ResponseEntity.ok(ApiResponse.success("User status updated", updated));
    }
}