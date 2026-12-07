package com.sumpositive.user.dto.response;

import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.UserStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailResponse {

    private UUID id;
    private UUID organizationId;
    private String organizationName;
    private String fullName;
    private String email;
    private String jobTitle;
    private String phoneNumber;
    private UUID departmentId;
    private String departmentName;
    private OrgRoleType orgRole;
    private UserStatus status;
    private List<TeamMembershipDto> teams;
    private List<ProjectMembershipDto> projects;
    private Instant lastLoginAt;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TeamMembershipDto {
        private UUID teamId;
        private String teamName;
        private boolean teamLead;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ProjectMembershipDto {
        private UUID projectId;
        private String projectKey;
        private String projectName;
        private ProjectRoleType projectRole;
    }
}