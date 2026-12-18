package com.sumpositive.user.controller;

import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.response.ApiResponse;
import com.sumpositive.user.dto.request.AcceptInvitationRequest;
import com.sumpositive.user.dto.request.InviteUserRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.service.InvitationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.UUID;

@RestController
@RequestMapping(AppConstants.API_V1_PREFIX + "/invitations")
@RequiredArgsConstructor
@Tag(name = "User Invitations", description = "Organization user onboarding, invitation acceptance, and revocation")
public class InvitationController {

    private final InvitationService invitationService;

    @PostMapping
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Invite a person to join the organization with an assigned organization role")
    public ResponseEntity<ApiResponse<UUID>> inviteUser(@Valid @RequestBody InviteUserRequest request) {
        UUID invitationId = invitationService.inviteUser(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.created("Invitation sent successfully", invitationId));
    }

    @PostMapping("/accept")
    @Operation(summary = "Accept a pending organization invitation and activate user membership")
    public ResponseEntity<ApiResponse<UserDetailResponse>> acceptInvitation(
            @Valid @RequestBody AcceptInvitationRequest request) {
        UserDetailResponse activatedUser = invitationService.acceptInvitation(request);
        return ResponseEntity.ok(ApiResponse.success("Invitation accepted", activatedUser));
    }

    @PostMapping("/decline")
    @Operation(summary = "Decline a pending organization invitation")
    public ResponseEntity<ApiResponse<Void>> declineInvitation(@RequestParam String token) {
        invitationService.declineInvitation(token);
        return ResponseEntity.ok(ApiResponse.success("Invitation declined", null));
    }

    @GetMapping("/users/{userId}/resendable")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Get the latest resendable invitation for an organization user")
    public ResponseEntity<ApiResponse<UUID>> getResendableInvitation(@PathVariable UUID userId) {
        UUID invitationId = invitationService.getResendableInvitationId(userId);
        return ResponseEntity.ok(ApiResponse.success(invitationId));
    }

    @PostMapping("/{invitationId}/resend")
    @PreAuthorize("hasAuthority('" + PermissionCodes.ORG_MANAGE_USERS + "')")
    @Operation(summary = "Resend and extend expiry of a pending invitation")
    public ResponseEntity<ApiResponse<Void>> resendInvitation(@PathVariable UUID invitationId) {
        invitationService.resendInvitation(invitationId);
        return ResponseEntity.ok(ApiResponse.success("Invitation resent successfully", null));
    }
}