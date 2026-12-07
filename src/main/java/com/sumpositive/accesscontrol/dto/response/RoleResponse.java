package com.sumpositive.accesscontrol.dto.response;

import com.sumpositive.common.enums.RoleScope;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RoleResponse {

    private UUID id;
    private RoleScope scope;
    private String roleCode;
    private String displayName;
    private String description;
    private boolean systemDefined;
    private Set<String> permissions;
    private Instant updatedAt;
}