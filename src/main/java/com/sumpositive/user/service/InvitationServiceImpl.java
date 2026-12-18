package com.sumpositive.user.service;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.enums.InvitationStatus;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.service.EmailService;
import com.sumpositive.common.util.KeyGeneratorUtil;
import com.sumpositive.common.util.PasswordGeneratorUtil;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.user.dto.request.AcceptInvitationRequest;
import com.sumpositive.user.dto.request.InviteUserRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.entity.UserInvitation;
import com.sumpositive.user.mapper.UserMapper;
import com.sumpositive.user.repository.UserInvitationRepository;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class InvitationServiceImpl implements InvitationService {

    private final UserInvitationRepository userInvitationRepository;
    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final DepartmentRepository departmentRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final UserMapper userMapper;
    private final EmailService emailService;

    @Override
    @Transactional
    public UUID inviteUser(InviteUserRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String normalizedEmail = request.getEmail().trim().toLowerCase(Locale.ROOT);

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new DuplicateResourceException("User", "email", normalizedEmail);
        }

        if (userInvitationRepository.existsByOrganizationIdAndEmailIgnoreCaseAndStatus(
                orgId, normalizedEmail, InvitationStatus.PENDING)) {
            throw new DuplicateResourceException("UserInvitation", "email", normalizedEmail);
        }

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        Role resolvedRole = resolveOrganizationRole(orgId, request.getOrgRole());

        // 1. Generate random password & store BCrypt hash in DB with mustResetPassword = true
        String rawRandomPassword = PasswordGeneratorUtil.generateRandomPassword(12);

        User invitedUser = User.builder()
                .organization(organization)
                .fullName(request.getFullName().trim())
                .email(normalizedEmail)
                .jobTitle(request.getJobTitle())
                .department(department)
                .passwordHash(passwordEncoder.encode(rawRandomPassword))
                .mustResetPassword(true)
                .status(UserStatus.ACTIVE)
                .build();
        User savedUser = userRepository.save(invitedUser);

        String inviterEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);

        UserOrgRole userOrgRole = UserOrgRole.builder()
                .organization(organization)
                .user(savedUser)
                .role(resolvedRole)
                .assignedBy(inviterEmail)
                .build();
        userOrgRoleRepository.save(userOrgRole);

        Instant now = Instant.now();
        UserInvitation invitation = UserInvitation.builder()
                .organization(organization)
                .email(normalizedEmail)
                .fullName(request.getFullName().trim())
                .jobTitle(request.getJobTitle())
                .department(department)
                .assignedOrgRole(request.getOrgRole())
                .invitationToken(KeyGeneratorUtil.generateInvitationToken())
                .status(InvitationStatus.ACCEPTED)
                .acceptedAt(now)
                .expiresAt(now.plus(AppConstants.INVITATION_EXPIRY_HOURS, ChronoUnit.HOURS))
                .invitedBy(inviterEmail)
                .build();

        UserInvitation savedInvitation = userInvitationRepository.save(invitation);

        // 2. Send email ID + random password to the user
        emailService.sendLoginCredentialsEmail(savedUser.getEmail(), savedUser.getFullName(), rawRandomPassword);

        log.info("Created auto-accepted invitation {} for '{}' in organization {}", savedInvitation.getId(), normalizedEmail, orgId);
        return savedInvitation.getId();
    }

    @Override
    @Transactional
    public UserDetailResponse acceptInvitation(AcceptInvitationRequest request) {
        UserInvitation invitation = userInvitationRepository.findByInvitationToken(request.getToken().trim())
                .orElseThrow(() -> new ResourceNotFoundException("UserInvitation", "token", "provided"));

        if (invitation.getStatus() != InvitationStatus.PENDING && invitation.getStatus() != InvitationStatus.ACCEPTED) {
            throw new BusinessRuleException(
                    "USR-001",
                    "Invitation cannot be accepted (current status: " + invitation.getStatus() + ")");
        }

        if (invitation.getStatus() == InvitationStatus.PENDING && invitation.isExpired()) {
            invitation.setStatus(InvitationStatus.EXPIRED);
            userInvitationRepository.save(invitation);
            throw new BusinessRuleException("USR-002", "Invitation link has expired");
        }

        UUID orgId = invitation.getOrganization().getId();
        User user = userRepository.findByEmailIgnoreCaseAndOrganizationId(invitation.getEmail(), orgId)
                .orElseGet(() -> User.builder()
                        .organization(invitation.getOrganization())
                        .email(invitation.getEmail())
                        .department(invitation.getDepartment())
                        .build());

        user.setFullName(request.getFullName().trim());
        if (StringUtils.hasText(request.getJobTitle())) {
            user.setJobTitle(request.getJobTitle().trim());
        } else if (user.getJobTitle() == null) {
            user.setJobTitle(invitation.getJobTitle());
        }

        if (StringUtils.hasText(request.getPassword())) {
            user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
            user.setMustResetPassword(false);
        } else if (user.getPasswordHash() == null) {
            String rawRandomPassword = PasswordGeneratorUtil.generateRandomPassword(12);
            user.setPasswordHash(passwordEncoder.encode(rawRandomPassword));
            user.setMustResetPassword(true);
            emailService.sendLoginCredentialsEmail(user.getEmail(), user.getFullName(), rawRandomPassword);
        }

        user.setStatus(UserStatus.ACTIVE);
        user.setStatusReason(null);
        User activatedUser = userRepository.save(user);

        Role resolvedRole = resolveOrganizationRole(orgId, invitation.getAssignedOrgRole());

        UserOrgRole userOrgRole = userOrgRoleRepository
                .findByOrganizationIdAndUserId(orgId, activatedUser.getId())
                .orElseGet(() -> UserOrgRole.builder()
                        .organization(invitation.getOrganization())
                        .user(activatedUser)
                        .build());
        userOrgRole.setRole(resolvedRole);
        userOrgRole.setAssignedBy(invitation.getInvitedBy());
        userOrgRoleRepository.save(userOrgRole);

        if (invitation.getStatus() != InvitationStatus.ACCEPTED) {
            invitation.setStatus(InvitationStatus.ACCEPTED);
            invitation.setAcceptedAt(Instant.now());
            userInvitationRepository.save(invitation);
        }

        log.info("Invitation {} accepted; user {} is ACTIVE", invitation.getId(), activatedUser.getEmail());

        return userMapper.toUserDetailResponse(
                activatedUser,
                invitation.getAssignedOrgRole(),
                List.of(),
                List.of());
    }

    @Override
    @Transactional
    public void declineInvitation(String token) {
        UserInvitation invitation = userInvitationRepository.findByInvitationToken(token.trim())
                .orElseThrow(() -> new ResourceNotFoundException("UserInvitation", "token", "provided"));

        if (invitation.getStatus() == InvitationStatus.REVOKED || invitation.getStatus() == InvitationStatus.EXPIRED) {
            throw new BusinessRuleException("USR-001", "Invitation cannot be declined");
        }

        invitation.setStatus(InvitationStatus.REVOKED);
        userInvitationRepository.save(invitation);

        userRepository.findByEmailIgnoreCaseAndOrganizationId(
                        invitation.getEmail(), invitation.getOrganization().getId())
                .filter(u -> u.getStatus() == UserStatus.INVITED)
                .ifPresent(u -> {
                    u.setStatus(UserStatus.DEACTIVATED);
                    u.setStatusReason("Invitation declined by invitee");
                    userRepository.save(u);
                });
    }

    @Override
    public UUID getResendableInvitationId(UUID userId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        return userInvitationRepository.findInvitationIdsByOrganizationAndEmail(
                        orgId, user.getEmail(), InvitationStatus.REVOKED, PageRequest.of(0, 1))
                .stream()
                .findFirst()
                .orElse(null);
    }

    @Override
    @Transactional
    public void resendInvitation(UUID invitationId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UserInvitation invitation = userInvitationRepository.findByIdAndOrganizationId(invitationId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("UserInvitation", "id", invitationId));

        if (invitation.getStatus() == InvitationStatus.REVOKED) {
            throw new BusinessRuleException("USR-003", "Cannot resend a revoked invitation");
        }

        String rawRandomPassword = PasswordGeneratorUtil.generateRandomPassword(12);
        userRepository.findByEmailIgnoreCaseAndOrganizationId(invitation.getEmail(), orgId)
                .ifPresent(user -> {
                    user.setPasswordHash(passwordEncoder.encode(rawRandomPassword));
                    user.setMustResetPassword(true);
                    user.setStatus(UserStatus.ACTIVE);
                    userRepository.save(user);
                });

        invitation.setInvitationToken(KeyGeneratorUtil.generateInvitationToken());
        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setAcceptedAt(Instant.now());
        invitation.setExpiresAt(Instant.now().plus(AppConstants.INVITATION_EXPIRY_HOURS, ChronoUnit.HOURS));
        invitation.setInvitedBy(SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR));
        userInvitationRepository.save(invitation);

        emailService.sendLoginCredentialsEmail(invitation.getEmail(), invitation.getFullName(), rawRandomPassword);
        log.info("Resent invitation {} for '{}' with new random password", invitationId, invitation.getEmail());
    }

    private Role resolveOrganizationRole(UUID orgId, OrgRoleType orgRoleType) {
        String roleCode = orgRoleType.name();
        return roleRepository.findByOrganizationIdAndScopeAndRoleCode(orgId, RoleScope.ORGANIZATION, roleCode)
                .or(() -> roleRepository.findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.ORGANIZATION, roleCode))
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", roleCode));
    }
}