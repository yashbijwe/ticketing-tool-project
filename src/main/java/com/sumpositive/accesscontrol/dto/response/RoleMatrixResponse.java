package com.sumpositive.accesscontrol.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleMatrixResponse {

    private UUID organizationId;
    private List<PermissionCatalogItemDto> availablePermissions;
    private List<RoleEntryDto> roles;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionCatalogItemDto {
        private UUID id;
        private String code;
        private String name;
        private String description;
        private String module;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RoleEntryDto {
        private UUID roleId;
        private String roleCode;
        private String roleName;
        private String description;
        private boolean systemDefault;
        private Set<String> grantedPermissionCodes;
    }
}