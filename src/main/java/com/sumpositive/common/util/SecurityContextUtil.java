package com.sumpositive.common.util;

import com.sumpositive.common.enums.PermissionScope;
import com.sumpositive.common.exception.AccessDeniedOperationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.oauth2.core.user.OAuth2User;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

public final class SecurityContextUtil {

    private SecurityContextUtil() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Optional<Authentication> getAuthentication() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !authentication.isAuthenticated()
                || "anonymousUser".equals(authentication.getPrincipal())) {
            return Optional.empty();
        }
        return Optional.of(authentication);
    }

    public static Optional<String> getCurrentUserEmail() {
        return getAuthentication().map(auth -> {
            Object principal = auth.getPrincipal();
            if (principal instanceof UserDetails userDetails) {
                return userDetails.getUsername();
            }
            if (principal instanceof OAuth2User oAuth2User) {
                Object email = oAuth2User.getAttribute("email");
                return email != null ? email.toString() : oAuth2User.getName();
            }
            if (principal instanceof Map<?, ?> claims) {
                Object email = claims.get("email");
                if (email != null) {
                    return email.toString();
                }
            }
            return auth.getName();
        });
    }

    public static String requireCurrentUserEmail() {
        return getCurrentUserEmail()
                .orElseThrow(() -> new AccessDeniedOperationException("Authentication is required to access this resource"));
    }

    public static Optional<UUID> getCurrentUserId() {
        return extractUuidClaim("userId");
    }

    public static UUID requireCurrentUserId() {
        return getCurrentUserId()
                .orElseThrow(() -> new AccessDeniedOperationException("Authenticated user ID is missing from security context"));
    }

    public static Optional<UUID> getCurrentOrganizationId() {
        return extractUuidClaim("organizationId");
    }

    public static UUID requireCurrentOrganizationId() {
        return getCurrentOrganizationId()
                .orElseThrow(() -> new AccessDeniedOperationException(
                        "User does not belong to an active organization workspace",
                        PermissionScope.ORGANIZATION,
                        null));
    }

    public static Set<String> getCurrentAuthorities() {
        return getAuthentication()
                .map(auth -> auth.getAuthorities().stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toUnmodifiableSet()))
                .orElseGet(Set::of);
    }

    public static boolean hasAuthority(String authority) {
        return authority != null && getCurrentAuthorities().contains(authority);
    }

    private static Optional<UUID> extractUuidClaim(String claimKey) {
        return getAuthentication().flatMap(auth -> {
            Object details = auth.getDetails();
            if (details instanceof Map<?, ?> detailsMap && detailsMap.get(claimKey) != null) {
                return parseUuid(detailsMap.get(claimKey).toString());
            }
            Object principal = auth.getPrincipal();
            if (principal instanceof Map<?, ?> principalMap && principalMap.get(claimKey) != null) {
                return parseUuid(principalMap.get(claimKey).toString());
            }
            if (principal instanceof OAuth2User oAuth2User) {
                Object attr = oAuth2User.getAttribute(claimKey);
                if (attr != null) {
                    return parseUuid(attr.toString());
                }
            }
            return Optional.empty();
        });
    }

    private static Optional<UUID> parseUuid(String value) {
        try {
            return Optional.of(UUID.fromString(value));
        } catch (IllegalArgumentException ex) {
            return Optional.empty();
        }
    }
}