package com.sumpositive.platform.service;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.enums.InvitationStatus;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.service.EmailService;
import com.sumpositive.common.util.KeyGeneratorUtil;
import com.sumpositive.common.util.PasswordGeneratorUtil;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.entity.OrganizationSettings;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.organization.repository.OrganizationSettingsRepository;
import com.sumpositive.platform.dto.request.OnboardOrganizationRequest;
import com.sumpositive.platform.dto.request.UpdatePlatformDefaultsRequest;
import com.sumpositive.platform.dto.response.PlatformAuditSummaryResponse;
import com.sumpositive.platform.dto.response.PlatformTemplateResponse;
import com.sumpositive.platform.entity.PlatformConfig;
import com.sumpositive.platform.entity.ProjectTemplate;
import com.sumpositive.platform.mapper.PlatformMapper;
import com.sumpositive.platform.repository.PlatformConfigRepository;
import com.sumpositive.platform.repository.ProjectTemplateRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.entity.UserInvitation;
import com.sumpositive.user.repository.UserInvitationRepository;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PlatformServiceImpl implements PlatformService {

    private static final String GLOBAL_CONFIG_KEY = "GLOBAL_DEFAULT";

    private final PlatformConfigRepository platformConfigRepository;
    private final ProjectTemplateRepository projectTemplateRepository;
    private final PlatformMapper platformMapper;

    private final OrganizationRepository organizationRepository;
    private final OrganizationSettingsRepository organizationSettingsRepository;
    private final UserRepository userRepository;
    private final UserInvitationRepository userInvitationRepository;
    private final RoleRepository roleRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Override
    @Transactional
    public UUID onboardOrganization(OnboardOrganizationRequest request) {
        String normalizedDomain = request.getPrimaryDomain().trim().toLowerCase(Locale.ROOT);
        if (organizationRepository.existsByPrimaryDomainIgnoreCase(normalizedDomain)) {
            throw new DuplicateResourceException("Organization", "primaryDomain", normalizedDomain);
        }

        String normalizedAdminEmail = request.getAdminEmail().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedAdminEmail)) {
            throw new DuplicateResourceException("User", "email", normalizedAdminEmail);
        }

        PlatformConfig defaults = getOrCreateGlobalConfig();

        Organization organization = Organization.builder()
                .name(request.getOrganizationName().trim())
                .primaryDomain(normalizedDomain)
                .description(request.getDescription())
                .active(true)
                .build();
        Organization savedOrg = organizationRepository.save(organization);

        OrganizationSettings settings = OrganizationSettings.builder()
                .organization(savedOrg)
                .ticketPrefix(defaults.getDefaultTicketPrefix())
                .supportPrefix(defaults.getDefaultSupportPrefix())
                .maxAttachmentMb(defaults.getDefaultMaxAttachmentMb())
                .timezone(defaults.getDefaultTimezone())
                .dateFormat(AppConstants.DEFAULT_DATE_FORMAT)
                .reopenResolvedOnReply(true)
                .m365SsoEnabled(true)
                .build();
        organizationSettingsRepository.save(settings);

        String randomPassword = PasswordGeneratorUtil.generateRandomPassword(12);

        User initialAdmin = User.builder()
                .organization(savedOrg)
                .fullName(request.getAdminFullName().trim())
                .email(normalizedAdminEmail)
                .passwordHash(passwordEncoder.encode(randomPassword))
                .mustResetPassword(true)
                .status(UserStatus.ACTIVE)
                .build();
        User savedAdmin = userRepository.save(initialAdmin);

        String inviterEmail = SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR);
        Role orgAdminRole = resolveOrganizationRole(savedOrg.getId(), OrgRoleType.ORG_ADMIN);
        userOrgRoleRepository.save(UserOrgRole.builder()
                .organization(savedOrg)
                .user(savedAdmin)
                .role(orgAdminRole)
                .assignedBy(inviterEmail)
                .build());

        Instant now = Instant.now();
        UserInvitation invitation = UserInvitation.builder()
                .organization(savedOrg)
                .email(normalizedAdminEmail)
                .fullName(request.getAdminFullName().trim())
                .assignedOrgRole(OrgRoleType.ORG_ADMIN)
                .invitationToken(KeyGeneratorUtil.generateInvitationToken())
                .status(InvitationStatus.ACCEPTED)
                .acceptedAt(now)
                .expiresAt(now.plus(AppConstants.INVITATION_EXPIRY_HOURS, ChronoUnit.HOURS))
                .invitedBy(inviterEmail)
                .build();
        userInvitationRepository.save(invitation);

        emailService.sendLoginCredentialsEmail(savedAdmin.getEmail(), savedAdmin.getFullName(), randomPassword);

        log.info("Onboarded organization '{}' ({}) with initial ORG_ADMIN '{}'",
                savedOrg.getName(), savedOrg.getId(), savedAdmin.getEmail());

        return savedOrg.getId();
    }

    @Override
    public List<PlatformTemplateResponse> getAllProjectTemplates() {
        List<ProjectTemplate> templates = projectTemplateRepository.findAllByActiveTrueOrderByNameAsc();
        return platformMapper.toTemplateResponseList(templates);
    }

    @Override
    public PlatformTemplateResponse getProjectTemplateByCode(String templateCode) {
        ProjectTemplate template = projectTemplateRepository.findByTemplateCodeIgnoreCase(templateCode.trim())
                .orElseThrow(() -> new ResourceNotFoundException("ProjectTemplate", "templateCode", templateCode));
        return platformMapper.toTemplateResponse(template);
    }

    @Override
    @Transactional
    public void updatePlatformDefaults(UpdatePlatformDefaultsRequest request) {
        PlatformConfig config = getOrCreateGlobalConfig();
        platformMapper.updatePlatformConfigFromRequest(request, config);
        config.setUpdatedBy(SecurityContextUtil.getCurrentUserEmail().orElse(AppConstants.SYSTEM_ACTOR));
        platformConfigRepository.save(config);
    }

    @Override
    public PlatformAuditSummaryResponse getPlatformAuditSummary() {
        long totalOrgs = organizationRepository.count();
        long activeOrgs = organizationRepository.countByActiveTrue();
        long totalUsers = userRepository.count();
        long activeTemplates = projectTemplateRepository.countByActiveTrue();

        List<PlatformAuditSummaryResponse.RecentOrgOnboardingItem> recentOnboardings =
                organizationRepository.findTop10ByOrderByCreatedAtDesc()
                        .stream()
                        .map(org -> PlatformAuditSummaryResponse.RecentOrgOnboardingItem.builder()
                                .organizationId(org.getId())
                                .organizationName(org.getName())
                                .primaryDomain(org.getPrimaryDomain())
                                .onboardedBy(org.getCreatedBy())
                                .onboardedAt(org.getCreatedAt())
                                .build())
                        .toList();

        return PlatformAuditSummaryResponse.builder()
                .totalOrganizations(totalOrgs)
                .activeOrganizations(activeOrgs)
                .totalPlatformUsers(totalUsers)
                .activeTemplatesCount(activeTemplates)
                .recentOnboardings(recentOnboardings)
                .build();
    }

    private Role resolveOrganizationRole(UUID orgId, OrgRoleType orgRoleType) {
        String roleCode = orgRoleType.name();
        return roleRepository.findByOrganizationIdAndScopeAndRoleCode(orgId, RoleScope.ORGANIZATION, roleCode)
                .or(() -> roleRepository.findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.ORGANIZATION, roleCode))
                .orElseThrow(() -> new ResourceNotFoundException("Role", "roleCode", roleCode));
    }

    private PlatformConfig getOrCreateGlobalConfig() {
        return platformConfigRepository.findByConfigKey(GLOBAL_CONFIG_KEY)
                .orElseGet(() -> platformConfigRepository.save(
                        PlatformConfig.builder()
                                .configKey(GLOBAL_CONFIG_KEY)
                                .build()));
    }
}