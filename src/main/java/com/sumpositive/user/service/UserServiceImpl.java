package com.sumpositive.user.service;

import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.common.enums.InvitationStatus;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.TeamMember;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.TeamMemberRepository;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.user.dto.request.ChangeUserStatusRequest;
import com.sumpositive.user.dto.request.UpdateUserProfileRequest;
import com.sumpositive.user.dto.response.UserDetailResponse;
import com.sumpositive.user.dto.response.UserDirectoryStatsResponse;
import com.sumpositive.user.dto.response.UserSummaryResponse;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.mapper.UserMapper;
import com.sumpositive.user.repository.UserInvitationRepository;
import com.sumpositive.user.repository.UserRepository;
import com.sumpositive.user.specification.UserSpecification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final UserInvitationRepository userInvitationRepository;
    private final DepartmentRepository departmentRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserOrgRoleRepository userOrgRoleRepository;
    private final ProjectMemberRepository projectMemberRepository;
    private final UserMapper userMapper;

    @Override
    public UserDetailResponse getCurrentUserProfile() {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID currentUserId = SecurityContextUtil.requireCurrentUserId();

        User user = userRepository.findByIdAndOrganizationIdWithDetails(currentUserId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", currentUserId));

        return buildUserDetail(user, orgId);
    }

    @Override
    public UserDirectoryStatsResponse getDirectoryStats() {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        long activeUsers = userRepository.countByOrganizationIdAndStatus(orgId, UserStatus.ACTIVE);
        long pendingInvites = userInvitationRepository.countByOrganizationIdAndStatus(orgId, InvitationStatus.PENDING);
        long deactivatedUsers = userRepository.countByOrganizationIdAndStatus(orgId, UserStatus.DEACTIVATED);
        long orgAdmins = userOrgRoleRepository.countByOrganizationIdAndRoleCodeAndUserStatus(
                orgId, OrgRoleType.ORG_ADMIN.name(), UserStatus.ACTIVE);

        return UserDirectoryStatsResponse.builder()
                .activeUsers(activeUsers)
                .pendingInvites(pendingInvites)
                .deactivatedUsers(deactivatedUsers)
                .orgAdmins(orgAdmins)
                .build();
    }

    @Override
    public PagedResponse<UserSummaryResponse> getUsers(
            String search,
            UUID departmentId,
            OrgRoleType role,
            UserStatus status,
            Pageable pageable) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();

        Page<User> userPage = userRepository.findAll(
                UserSpecification.filterBy(orgId, search, departmentId, role, status),
                pageable);

        List<UUID> userIds = userPage.getContent().stream().map(User::getId).toList();
        Map<UUID, OrgRoleType> roleByUserId = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (UserOrgRole assignment : userOrgRoleRepository.findAllByOrganizationIdAndUserIdIn(orgId, userIds)) {
                if (assignment.getUser() != null && assignment.getUser().getId() != null && assignment.getRole() != null) {
                    roleByUserId.putIfAbsent(
                            assignment.getUser().getId(),
                            toOrgRoleType(assignment.getRole().getRoleCode()));
                }
            }
        }

        Page<UserSummaryResponse> mappedPage = userPage.map(user ->
                userMapper.toUserSummaryResponse(user, roleByUserId.get(user.getId())));

        return PagedResponse.from(mappedPage);
    }

    @Override
    public UserDetailResponse getUserById(UUID userId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        User user = userRepository.findByIdAndOrganizationIdWithDetails(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        return buildUserDetail(user, orgId);
    }

    @Override
    @Transactional
    public UserDetailResponse updateUserProfile(UUID userId, UpdateUserProfileRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        User user = userRepository.findByIdAndOrganizationIdWithDetails(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        Department department = null;
        if (request.getDepartmentId() != null) {
            department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                    .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));
        }

        user.setFullName(request.getFullName().trim());
        user.setDepartment(department);
        user.setJobTitle(request.getJobTitle());
        user.setPhoneNumber(request.getPhoneNumber());

        User saved = userRepository.save(user);
        return buildUserDetail(saved, orgId);
    }

    @Override
    @Transactional
    public UserDetailResponse changeUserStatus(UUID userId, ChangeUserStatusRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        UUID actorUserId = SecurityContextUtil.requireCurrentUserId();

        if (actorUserId.equals(userId) && request.getStatus() == UserStatus.DEACTIVATED) {
            throw new BusinessRuleException("BR-012", "You cannot deactivate your own user account");
        }

        User user = userRepository.findByIdAndOrganizationIdWithDetails(userId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("User", "id", userId));

        if (request.getStatus() == UserStatus.INVITED) {
            throw new BusinessRuleException("BR-012", "Cannot manually revert a user back to INVITED status");
        }

        if (request.getStatus() == UserStatus.DEACTIVATED && user.getStatus() == UserStatus.ACTIVE) {
            boolean isOrgAdmin = userOrgRoleRepository.findByOrganizationIdAndUserId(orgId, userId)
                    .map(a -> OrgRoleType.ORG_ADMIN.name().equals(a.getRole().getRoleCode()))
                    .orElse(false);

            if (isOrgAdmin) {
                long activeAdminCount = userOrgRoleRepository.countByOrganizationIdAndRoleCodeAndUserStatus(
                        orgId, OrgRoleType.ORG_ADMIN.name(), UserStatus.ACTIVE);
                if (activeAdminCount <= 1) {
                    throw new BusinessRuleException(
                            "RBAC-001",
                            "Cannot deactivate the last active Organization Admin");
                }
            }
        }

        user.setStatus(request.getStatus());
        user.setStatusReason(request.getReason());
        User saved = userRepository.save(user);

        log.info("Changed status of user {} in org {} to {}", userId, orgId, request.getStatus());
        return buildUserDetail(saved, orgId);
    }

    private UserDetailResponse buildUserDetail(User user, UUID orgId) {
        OrgRoleType orgRole = userOrgRoleRepository.findByOrganizationIdAndUserId(orgId, user.getId())
                .map(UserOrgRole::getRole)
                .map(role -> toOrgRoleType(role.getRoleCode()))
                .orElse(null);

        List<UserDetailResponse.TeamMembershipDto> teams = teamMemberRepository.findAllByUserIdWithTeam(user.getId())
                .stream()
                .map(this::toTeamMembershipDto)
                .toList();

        List<UserDetailResponse.ProjectMembershipDto> projects = projectMemberRepository
                .findAllByUserIdAndProjectOrganizationId(user.getId(), orgId)
                .stream()
                .map(this::toProjectMembershipDto)
                .toList();

        return userMapper.toUserDetailResponse(user, orgRole, teams, projects);
    }

    private OrgRoleType toOrgRoleType(String roleCode) {
        if (roleCode == null) {
            return null;
        }
        try {
            return OrgRoleType.valueOf(roleCode);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private UserDetailResponse.TeamMembershipDto toTeamMembershipDto(TeamMember member) {
        return UserDetailResponse.TeamMembershipDto.builder()
                .teamId(member.getTeam().getId())
                .teamName(member.getTeam().getName())
                .teamLead(member.isTeamLead())
                .build();
    }

    private UserDetailResponse.ProjectMembershipDto toProjectMembershipDto(ProjectMember member) {
        return UserDetailResponse.ProjectMembershipDto.builder()
                .projectId(member.getProject().getId())
                .projectKey(member.getProject().getProjectKey())
                .projectName(member.getProject().getName())
                .projectRole(member.getProjectRole())
                .build();
    }
}