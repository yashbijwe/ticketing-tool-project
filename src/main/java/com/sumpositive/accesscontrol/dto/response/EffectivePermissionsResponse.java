package com.sumpositive.accesscontrol.dto.response;

import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.ProjectRoleType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EffectivePermissionsResponse {

    private UUID userId;
    private String fullName;
    private String email;
    private UUID organizationId;
    private boolean platformSuperAdmin;
    private OrgRoleType organizationRole;
    private Set<String> organizationPermissions;
    private Map<UUID, ProjectRoleSummaryDto> projectRoles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectRoleSummaryDto {
        private UUID projectId;
        private String projectKey;
        private String projectName;
        private ProjectRoleType projectRole;
        private Set<String> effectiveProjectPermissions;
    }
}