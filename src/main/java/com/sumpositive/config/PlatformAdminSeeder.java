package com.sumpositive.config;

import com.sumpositive.accesscontrol.entity.Permission;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.RolePermission;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.PermissionRepository;
import com.sumpositive.accesscontrol.repository.RoleRepository;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.constants.AppConstants;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.RoleScope;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.entity.OrganizationSettings;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.bootstrap.enabled", havingValue = "true", matchIfMissing = true)
public class PlatformAdminSeeder implements ApplicationRunner {

    private final UserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final RoleRepository roleRepository;
    private final PermissionRepository permissionRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.bootstrap.admin-email:superadmin@sumpositive.com}")
    private String adminEmail;

    @Value("${app.bootstrap.admin-password:Admin@12345}")
    private String adminPassword;

    @Value("${app.bootstrap.admin-full-name:Platform Super Admin}")
    private String adminFullName;

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String normalizedEmail = adminEmail.trim().toLowerCase(Locale.ROOT);

        // 1. Ensure Platform Host Organization exists
        Organization platformOrg = organizationRepository.findByPrimaryDomainIgnoreCase("sumpositive.com")
                .orElseGet(() -> {
                    Organization org = Organization.builder()
                            .name("SumPositive Platform")
                            .primaryDomain("sumpositive.com")
                            .description("Default host organization for Platform Super Administrators")
                            .active(true)
                            .createdBy(AppConstants.SYSTEM_ACTOR)
                            .build();
                    OrganizationSettings settings = OrganizationSettings.builder()
                            .organization(org)
                            .build();
                    org.setSettings(settings);
                    return organizationRepository.save(org);
                });

        // 2. Ensure PLATFORM_ADMIN role exists and stays synced with all permissions
        Role platformRole = roleRepository
                .findByOrganizationIsNullAndScopeAndRoleCode(RoleScope.PLATFORM, OrgRoleType.PLATFORM_ADMIN.name())
                .orElseGet(() -> roleRepository.save(Role.builder()
                        .roleCode(OrgRoleType.PLATFORM_ADMIN.name())
                        .scope(RoleScope.PLATFORM)
                        .displayName("Platform Super Administrator")
                        .description("Full platform-wide super admin access")
                        .systemDefined(true)
                        .build()));

        Set<UUID> existingPermIds = platformRole.getRolePermissions().stream()
                .map(rp -> rp.getPermission().getId())
                .collect(Collectors.toSet());

        List<Permission> allPermissions = permissionRepository.findAll();
        boolean addedPermissions = false;
        for (Permission permission : allPermissions) {
            if (!existingPermIds.contains(permission.getId())) {
                platformRole.getRolePermissions().add(RolePermission.builder()
                        .role(platformRole)
                        .permission(permission)
                        .build());
                addedPermissions = true;
            }
        }
        if (addedPermissions) {
            roleRepository.save(platformRole);
        }

        // 3. Create Super Admin user if absent
        User superAdmin = userRepository.findByEmailIgnoreCase(normalizedEmail)
                .orElseGet(() -> {
                    User saved = userRepository.save(User.builder()
                            .organization(platformOrg)
                            .email(normalizedEmail)
                            .passwordHash(passwordEncoder.encode(adminPassword))
                            .fullName(adminFullName)
                            .jobTitle("Super Administrator")
                            .status(UserStatus.ACTIVE)
                            .build());
                    log.info("Seeded Platform Super Admin account: {}", normalizedEmail);
                    return saved;
                });

        // 4. Ensure Super Admin role assignment exists
        if (userOrgRoleRepository.findByOrganizationIdAndUserId(platformOrg.getId(), superAdmin.getId()).isEmpty()) {
            userOrgRoleRepository.save(UserOrgRole.builder()
                    .organization(platformOrg)
                    .user(superAdmin)
                    .role(platformRole)
                    .assignedBy(AppConstants.SYSTEM_ACTOR)
                    .build());
        }
    }
}