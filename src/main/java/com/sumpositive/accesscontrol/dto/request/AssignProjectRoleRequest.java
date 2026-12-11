package com.sumpositive.accesscontrol.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignProjectRoleRequest {

    @NotNull(message = "User ID is required")
    private UUID userId;

    @NotBlank(message = "Project role is required")
    private String projectRole;
}