package com.sumpositive.user.mapper;

import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.dto.response.UserSummaryResponse;
import com.sumpositive.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class UserMapper {

    public UserSummaryResponse toUserSummaryResponse(User user, OrgRoleType orgRole) {
        if (user == null) {
            return null;
        }
        return UserSummaryResponse.builder()
                .id(user.getId())
                .fullName(user.getFullName())
                .email(user.getEmail())
                .jobTitle(user.getJobTitle())
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .orgRole(orgRole)
                .status(user.getStatus())
                .lastLoginAt(user.getLastLoginAt())
                .build();
    }

    public UserDetailResponse toUserDetailResponse(
            User user,
            OrgRoleType orgRole,
            List<UserDetailResponse.TeamMembershipDto> teams,
            List<UserDetailResponse.ProjectMembershipDto> projects) {
        if (user == null) {
            return null;
        }
        return UserDetailResponse.builder()
                .id(user.getId())
                .organizationId(user.getOrganization() != null ? user.getOrganization().getId() : null)
                .organizationName(user.getOrganization() != null ? user.getOrganization().getName() : null)
                .fullName(user.getFullName())
                .email(user.getEmail())
                .jobTitle(user.getJobTitle())
                .phoneNumber(user.getPhoneNumber())
                .departmentId(user.getDepartment() != null ? user.getDepartment().getId() : null)
                .departmentName(user.getDepartment() != null ? user.getDepartment().getName() : null)
                .orgRole(orgRole)
                .status(user.getStatus())
                .teams(teams != null ? teams : List.of())
                .projects(projects != null ? projects : List.of())
                .lastLoginAt(user.getLastLoginAt())
                .createdAt(user.getCreatedAt())
                .updatedAt(user.getUpdatedAt())
                .build();
    }
}