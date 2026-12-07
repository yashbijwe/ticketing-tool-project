package com.sumpositive.accesscontrol.mapper;

import com.sumpositive.accesscontrol.dto.response.PermissionMatrixResponse;
import com.sumpositive.accesscontrol.dto.response.RoleResponse;
import com.sumpositive.accesscontrol.entity.Permission;
import com.sumpositive.accesscontrol.entity.Role;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class AccessControlMapper {

    public RoleResponse toRoleResponse(Role role) {
        if (role == null) {
            return null;
        }
        Set<String> permissionCodes = role.getRolePermissions() == null
                ? Collections.emptySet()
                : role.getRolePermissions().stream()
                        .map(rp -> rp.getPermission().getCode())
                        .sorted()
                        .collect(Collectors.toCollection(LinkedHashSet::new));

        return RoleResponse.builder()
                .id(role.getId())
                .scope(role.getScope())
                .roleCode(role.getRoleCode())
                .displayName(role.getDisplayName())
                .description(role.getDescription())
                .systemDefined(role.isSystemDefined())
                .permissions(permissionCodes)
                .updatedAt(role.getUpdatedAt())
                .build();
    }

    public List<RoleResponse> toRoleResponseList(List<Role> roles) {
        if (roles == null) {
            return List.of();
        }
        return roles.stream()
                .map(this::toRoleResponse)
                .toList();
    }

    public PermissionMatrixResponse.PermissionItemDto toPermissionItemDto(Permission permission) {
        if (permission == null) {
            return null;
        }
        return PermissionMatrixResponse.PermissionItemDto.builder()
                .code(permission.getCode())
                .label(permission.getLabel())
                .description(permission.getDescription())
                .build();
    }

    public List<PermissionMatrixResponse.PermissionGroupDto> toPermissionCatalog(List<Permission> permissions) {
        if (permissions == null || permissions.isEmpty()) {
            return List.of();
        }

        Map<String, List<PermissionMatrixResponse.PermissionItemDto>> grouped = permissions.stream()
                .sorted(Comparator.comparing(Permission::getCategory).thenComparing(Permission::getCode))
                .collect(Collectors.groupingBy(
                        Permission::getCategory,
                        LinkedHashMap::new,
                        Collectors.mapping(this::toPermissionItemDto, Collectors.toList())
                ));

        return grouped.entrySet().stream()
                .map(entry -> PermissionMatrixResponse.PermissionGroupDto.builder()
                        .category(entry.getKey())
                        .items(entry.getValue())
                        .build())
                .toList();
    }
}