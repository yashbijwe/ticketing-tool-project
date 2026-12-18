package com.sumpositive.config;

import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final String BEARER_PREFIX = "Bearer ";

    private final JwtTokenProvider jwtTokenProvider;
    private final UserRepository userRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain) throws ServletException, IOException {

        String token = extractBearerToken(request);

        if (StringUtils.hasText(token) && jwtTokenProvider.validateToken(token)) {
            Claims claims = jwtTokenProvider.parseClaims(token);
            String email = claims.getSubject();
            String userIdStr = claims.get("userId", String.class);

            String organizationIdStr = claims.get("organizationId", String.class);
            if (!StringUtils.hasText(userIdStr) || !StringUtils.hasText(organizationIdStr)) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            UUID userId = UUID.fromString(userIdStr);
            UUID organizationId = UUID.fromString(organizationIdStr);
            User user = userRepository.findByIdAndOrganizationId(userId, organizationId).orElse(null);
            if (user == null || user.getStatus() != UserStatus.ACTIVE) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            boolean mustResetPassword = user.isMustResetPassword();
            String path = request.getRequestURI();
            if (mustResetPassword
                    && !path.equals("/api/v1/auth/change-password")
                    && !path.equals("/api/v1/auth/me")) {
                response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"success\":false,\"status\":403,\"message\":\"Password reset required. Call POST /api/v1/auth/change-password first.\"}"
                );
                return;
            }

            // The signed token identifies the session. Grants can change during its lifetime.
            var assignment = userOrgRoleRepository.findByOrganizationIdAndUserIdWithPermissions(organizationId, userId);
            if (assignment.isEmpty()) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            List<SimpleGrantedAuthority> authorities = assignment.get().getRole().getRolePermissions().stream()
                    .map(mapping -> new SimpleGrantedAuthority(mapping.getPermission().getCode()))
                    .distinct()
                    .toList();

            Map<String, Object> principalMap = new HashMap<>();
            principalMap.put("email", email);
            principalMap.put("userId", userIdStr);
            principalMap.put("organizationId", claims.get("organizationId", String.class));

            UsernamePasswordAuthenticationToken authentication =
                    new UsernamePasswordAuthenticationToken(principalMap, null, authorities);
            authentication.setDetails(principalMap);

            SecurityContextHolder.getContext().setAuthentication(authentication);
        }

        filterChain.doFilter(request, response);
    }

    private String extractBearerToken(HttpServletRequest request) {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (StringUtils.hasText(header) && header.startsWith(BEARER_PREFIX)) {
            return header.substring(BEARER_PREFIX.length()).trim();
        }
        return null;
    }
}