package com.sumpositive.user.service;

import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.user.dto.request.ChangeUserStatusRequest;
import com.sumpositive.user.dto.request.UpdateUserProfileRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.dto.response.UserDirectoryStatsResponse;
import com.sumpositive.user.dto.response.UserSummaryResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface UserService {

    UserDetailResponse getCurrentUserProfile();

    UserDirectoryStatsResponse getDirectoryStats();

    PagedResponse<UserSummaryResponse> getUsers(
            String search,
            UUID departmentId,
            OrgRoleType role,
            UserStatus status,
            Pageable pageable);

    UserDetailResponse getUserById(UUID userId);

    UserDetailResponse updateUserProfile(UUID userId, UpdateUserProfileRequest request);

    UserDetailResponse changeUserStatus(UUID userId, ChangeUserStatusRequest request);
}