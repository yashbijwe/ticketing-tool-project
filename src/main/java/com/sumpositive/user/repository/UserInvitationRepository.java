package com.sumpositive.user.repository;

import com.sumpositive.common.enums.InvitationStatus;
import com.sumpositive.user.entity.UserInvitation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface UserInvitationRepository extends JpaRepository<UserInvitation, UUID> {

    Optional<UserInvitation> findByInvitationToken(String invitationToken);

    Optional<UserInvitation> findByIdAndOrganizationId(UUID id, UUID organizationId);

    Optional<UserInvitation> findByOrganizationIdAndEmailIgnoreCaseAndStatus(
            UUID organizationId, String email, InvitationStatus status);

    boolean existsByOrganizationIdAndEmailIgnoreCaseAndStatus(
            UUID organizationId, String email, InvitationStatus status);

    List<UserInvitation> findAllByOrganizationIdAndStatusOrderByCreatedAtDesc(
            UUID organizationId, InvitationStatus status);

    long countByOrganizationIdAndStatus(UUID organizationId, InvitationStatus status);
}