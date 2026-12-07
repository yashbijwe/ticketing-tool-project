package com.sumpositive.accesscontrol.dto.response;

import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.ProjectRoleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserEffectivePermissionsResponse {

    private UUID userId;
    private UUID organizationId;
    private UUID projectId;
    private OrgRoleType orgRole;
    private ProjectRoleType projectRole;
    private Set<String> organizationPermissions;
    private Set<String> projectPermissions;
    private Set<String> effectivePermissions;
}