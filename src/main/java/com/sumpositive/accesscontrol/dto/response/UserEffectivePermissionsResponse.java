package com.sumpositive.accesscontrol.dto.response;

import java.util.Set;
import java.util.UUID;

import com.sumpositive.common.enums.OrgRoleType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEffectivePermissionsResponse {

    private UUID userId;
    private UUID organizationId;
    private UUID projectId;
    private OrgRoleType orgRole;
    private String projectRole;
    private Set<String> organizationPermissions;
    private Set<String> projectPermissions;
    private Set<String> effectivePermissions;
}