package com.sumpositive.accesscontrol.dto.request;

import com.sumpositive.common.enums.OrgRoleType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignOrgRoleRequest {

    @NotNull(message = "Organization role is required")
    private OrgRoleType orgRole;
}