package com.sumpositive.user.service;

import com.sumpositive.user.dto.request.AcceptInvitationRequest;
import com.sumpositive.user.dto.request.InviteUserRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;

import java.util.UUID;

public interface InvitationService {

    UUID inviteUser(InviteUserRequest request);

    UserDetailResponse acceptInvitation(AcceptInvitationRequest request);

    void declineInvitation(String token);

    UUID getResendableInvitationId(UUID userId);

    void resendInvitation(UUID invitationId);
}