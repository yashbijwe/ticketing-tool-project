package com.sumpositive.project.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectMemberResponse {

    private UUID id;
    private UUID userId;
    private String fullName;
    private String email;
    private String jobTitle;
    private String departmentName;
    private UserStatus userStatus;
    private ProjectRoleType projectRole;
    private boolean projectLead;
    private Instant assignedAt;
}