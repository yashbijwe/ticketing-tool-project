package com.sumpositive.user.dto.response;

import com.sumpositive.common.enums.OrgRoleType;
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
public class UserSummaryResponse {

    private UUID id;
    private String fullName;
    private String email;
    private String jobTitle;
    private UUID departmentId;
    private String departmentName;
    private OrgRoleType orgRole;
    private UserStatus status;
    private Instant lastLoginAt;
}