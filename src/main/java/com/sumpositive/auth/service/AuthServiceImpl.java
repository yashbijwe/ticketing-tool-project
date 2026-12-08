package com.sumpositive.auth.service;

import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.auth.dto.request.ChangePasswordRequest;
import com.sumpositive.auth.dto.request.ForgotPasswordRequest;
import com.sumpositive.auth.dto.request.LoginRequest;
import com.sumpositive.auth.dto.request.ResetPasswordRequest;
import com.sumpositive.auth.dto.response.AuthResponse;
import com.sumpositive.auth.dto.response.ForgotPasswordResponse;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.config.JwtTokenProvider;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;

    @Value("${spring.profiles.active:dev}")
    private String activeProfile;

    @Override
    @Transactional
    public AuthResponse login(LoginRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);

        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new BusinessRuleException("AUTH-001", "Invalid email or password"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "AUTH-002",
                    "Account is not active (current status: " + user.getStatus() + ")");
        }

        if (!user.getOrganization().isActive()) {
            throw new BusinessRuleException("AUTH-004", "Organization workspace is currently inactive");
        }

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("AUTH-001", "Invalid email or password");
        }

        UserOrgRole userOrgRole = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(user.getOrganization().getId(), user.getId())
                .orElseThrow(() -> new BusinessRuleException("AUTH-003", "No role assigned to this user"));

        String roleCode = userOrgRole.getRole().getRoleCode();
        List<String> permissions = userOrgRole.getRole().getRolePermissions().stream()
                .map(rp -> rp.getPermission().getCode())
                .distinct()
                .toList();

        String accessToken = jwtTokenProvider.generateToken(
                user.getId(),
                user.getEmail(),
                user.getOrganization().getId(),
                permissions
        );

        user.setLastLoginAt(Instant.now());
        userRepository.save(user);

        log.info("User {} logged in with role {}", user.getEmail(), roleCode);

        return AuthResponse.builder()
                .accessToken(accessToken)
                .tokenType("Bearer")
                .userId(user.getId())
                .organizationId(user.getOrganization().getId())
                .organizationName(user.getOrganization().getName())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .orgRole(roleCode)
                .mustResetPassword(user.isMustResetPassword())
                .permissions(permissions)
                .build();
    }

    @Override
    public AuthResponse getCurrentSession() {
        UUID userId = SecurityContextUtil.requireCurrentUserId();
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        User user = userRepository.findByIdAndOrganizationIdWithDetails(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        UserOrgRole userOrgRole = userOrgRoleRepository
                .findByOrganizationIdAndUserIdWithPermissions(orgId, userId)
                .orElseThrow(() -> new BusinessRuleException("AUTH-003", "No role assigned to this user"));

        List<String> permissions = userOrgRole.getRole().getRolePermissions().stream()
                .map(rp -> rp.getPermission().getCode())
                .distinct()
                .toList();

        return AuthResponse.builder()
                .tokenType("Bearer")
                .userId(user.getId())
                .organizationId(orgId)
                .organizationName(user.getOrganization().getName())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .orgRole(userOrgRole.getRole().getRoleCode())
                .mustResetPassword(user.isMustResetPassword())
                .permissions(permissions)
                .build();
    }

    @Override
    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<User> userOpt = userRepository.findByEmailIgnoreCase(email);

        String generatedToken = null;
        if (userOpt.isPresent() && userOpt.get().getStatus() == UserStatus.ACTIVE) {
            User user = userOpt.get();
            String resetJwt = jwtTokenProvider.generatePasswordResetToken(
                    user.getId(),
                    user.getEmail(),
                    user.getPasswordHash()
            );

            log.info("Issued stateless password reset token for user {}", user.getEmail());
            if ("dev".equalsIgnoreCase(activeProfile) || "local".equalsIgnoreCase(activeProfile)) {
                generatedToken = resetJwt;
            }
        }

        return ForgotPasswordResponse.builder()
                .message("If an active account exists with that email, password reset instructions have been issued.")
                .devResetToken(generatedToken)
                .build();
    }

    @Override
    @Transactional
    public void resetPassword(ResetPasswordRequest request) {
        Claims claims;
        try {
            claims = jwtTokenProvider.parseClaims(request.getToken().trim());
        } catch (ExpiredJwtException ex) {
            throw new BusinessRuleException("AUTH-007", "Password reset token has expired; please request a new one");
        } catch (JwtException | IllegalArgumentException ex) {
            throw new BusinessRuleException("AUTH-005", "Invalid password reset token");
        }

        if (!JwtTokenProvider.PURPOSE_PASSWORD_RESET.equals(claims.get("purpose", String.class))) {
            throw new BusinessRuleException("AUTH-005", "Invalid password reset token");
        }

        UUID userId = UUID.fromString(claims.get("userId", String.class));
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BusinessRuleException("AUTH-005", "Invalid password reset token"));

        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException("AUTH-002", "Cannot reset password for an inactive user account");
        }

        String tokenFingerprint = claims.get("pwdFp", String.class);
        String currentFingerprint = jwtTokenProvider.computePasswordFingerprint(user.getPasswordHash());
        if (!currentFingerprint.equals(tokenFingerprint)) {
            throw new BusinessRuleException("AUTH-006", "This password reset token has already been used or invalidated");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustResetPassword(false);
        userRepository.save(user);

        log.info("Password successfully reset for user {}", user.getEmail());
    }

    @Override
    @Transactional
    public void changePassword(ChangePasswordRequest request) {
        UUID userId = SecurityContextUtil.requireCurrentUserId();
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (user.getPasswordHash() == null || !passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("AUTH-008", "Current password is incorrect");
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new BusinessRuleException("AUTH-009", "New password must be different from your current password");
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        user.setMustResetPassword(false);
        userRepository.save(user);

        log.info("User {} changed their password", user.getEmail());
    }
}