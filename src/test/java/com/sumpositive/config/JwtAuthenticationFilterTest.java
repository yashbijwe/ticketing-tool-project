package com.sumpositive.config;

import com.sumpositive.accesscontrol.entity.*;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import io.jsonwebtoken.Claims;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.core.context.SecurityContextHolder;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

class JwtAuthenticationFilterTest {
    @Test
    void existingTokenUsesCurrentGrants() throws Exception {
        var jwt = mock(JwtTokenProvider.class);
        var users = mock(UserRepository.class);
        var assignments = mock(UserOrgRoleRepository.class);
        var filter = new JwtAuthenticationFilter(jwt, users, assignments);
        var userId = UUID.randomUUID();
        var org = UUID.randomUUID();
        var claims = mock(Claims.class);
        when(jwt.validateToken("session")).thenReturn(true);
        when(jwt.parseClaims("session")).thenReturn(claims);
        when(claims.get("userId", String.class)).thenReturn(userId.toString());
        when(claims.get("organizationId", String.class)).thenReturn(org.toString());
        when(claims.get("authorities", List.class)).thenReturn(List.of("OLD_GRANT"));
        var user = mock(User.class);
        when(user.getStatus()).thenReturn(UserStatus.ACTIVE);
        when(users.findByIdAndOrganizationId(userId, org)).thenReturn(Optional.of(user));
        var role = Role.builder().build();
        var assignment = UserOrgRole.builder().role(role).build();
        when(assignments.findByOrganizationIdAndUserIdWithPermissions(org, userId)).thenReturn(Optional.of(assignment));
        for (boolean allow : new boolean[]{false, true, false}) {
            role.getRolePermissions().clear();
            if (allow) role.getRolePermissions().add(RolePermission.builder()
                    .permission(Permission.builder().code("ORG_MANAGE_USERS").build()).build());
            var request = new MockHttpServletRequest();
            request.addHeader("Authorization", "Bearer session");
            try {
                filter.doFilter(request, new MockHttpServletResponse(), (req, res) -> {});
                var auth = SecurityContextHolder.getContext().getAuthentication();
                assertThat(auth.getAuthorities().stream().map(a -> a.getAuthority()).toList())
                        .isEqualTo(allow ? List.of("ORG_MANAGE_USERS") : List.of());
            } finally {
                SecurityContextHolder.clearContext();
            }
        }
    }
}
