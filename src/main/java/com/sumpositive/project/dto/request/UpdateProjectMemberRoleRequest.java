package com.sumpositive.project.dto.request;

import com.sumpositive.common.enums.ProjectRoleType;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UpdateProjectMemberRoleRequest {

    @NotNull(message = "Project role is required")
    private ProjectRoleType projectRole;
}