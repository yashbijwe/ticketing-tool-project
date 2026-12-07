package com.sumpositive.accesscontrol.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PermissionMatrixResponse {

    private List<RoleResponse> organizationRoles;
    private List<RoleResponse> projectRoles;
    private List<PermissionGroupDto> permissionCatalog;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionGroupDto {
        private String category;
        private List<PermissionItemDto> items;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class PermissionItemDto {
        private String code;
        private String label;
        private String description;
    }
}