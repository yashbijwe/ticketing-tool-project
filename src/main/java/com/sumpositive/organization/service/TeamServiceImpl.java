package com.sumpositive.organization.service;

import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.dto.request.AddTeamMemberRequest;
import com.sumpositive.organization.dto.request.CreateTeamRequest;
import com.sumpositive.organization.dto.response.TeamResponse;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.entity.Team;
import com.sumpositive.organization.entity.TeamMember;
import com.sumpositive.organization.mapper.TeamMapper;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.organization.repository.TeamMemberRepository;
import com.sumpositive.organization.repository.TeamRepository;
import com.sumpositive.organization.specification.TeamSpecification;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TeamServiceImpl implements TeamService {

    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final DepartmentRepository departmentRepository;
    private final OrganizationRepository organizationRepository;
    private final UserRepository userRepository;
    private final TeamMapper teamMapper;

    @Override
    public List<TeamResponse> getTeams(UUID departmentId, String search) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        List<Team> teams = teamRepository.findAll(
                TeamSpecification.filterBy(orgId, departmentId, search),
                Sort.by(Sort.Direction.ASC, "name"));
        return teamMapper.toTeamResponseList(teams);
    }

    @Override
    public TeamResponse getTeamById(UUID teamId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Team team = teamRepository.findByIdAndOrganizationId(teamId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));
        return teamMapper.toTeamResponse(team);
    }

    @Override
    @Transactional
    public TeamResponse createTeam(CreateTeamRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String trimmedName = request.getName().trim();

        if (teamRepository.existsByOrganizationIdAndNameIgnoreCase(orgId, trimmedName)) {
            throw new DuplicateResourceException("Team", "name", trimmedName);
        }

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        Department department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));

        User leadUser = request.getLeadUserId() != null
                ? resolveActiveOrgUser(request.getLeadUserId(), orgId)
                : null;

        Team team = Team.builder()
                .organization(organization)
                .department(department)
                .name(trimmedName)
                .description(request.getDescription())
                .leadUser(leadUser)
                .build();

        Set<UUID> memberIdsToAdd = new LinkedHashSet<>();
        if (leadUser != null) {
            memberIdsToAdd.add(leadUser.getId());
        }
        if (request.getInitialMemberIds() != null) {
            memberIdsToAdd.addAll(request.getInitialMemberIds());
        }

        for (UUID memberId : memberIdsToAdd) {
            User memberUser = memberId.equals(leadUser != null ? leadUser.getId() : null)
                    ? leadUser
                    : resolveActiveOrgUser(memberId, orgId);

            boolean isLead = leadUser != null && leadUser.getId().equals(memberUser.getId());
            team.getMembers().add(TeamMember.builder()
                    .team(team)
                    .user(memberUser)
                    .teamLead(isLead)
                    .build());
        }

        Team saved = teamRepository.save(team);
        return teamMapper.toTeamResponse(saved);
    }

    @Override
    @Transactional
    public TeamResponse updateTeam(UUID teamId, CreateTeamRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Team team = teamRepository.findByIdAndOrganizationId(teamId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));

        String trimmedName = request.getName().trim();
        if (teamRepository.existsByOrganizationIdAndNameIgnoreCaseAndIdNot(orgId, trimmedName, teamId)) {
            throw new DuplicateResourceException("Team", "name", trimmedName);
        }

        Department department = departmentRepository.findByIdAndOrganizationId(request.getDepartmentId(), orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", request.getDepartmentId()));

        User leadUser = request.getLeadUserId() != null
                ? resolveActiveOrgUser(request.getLeadUserId(), orgId)
                : null;

        team.setName(trimmedName);
        team.setDescription(request.getDescription());
        team.setDepartment(department);
        team.setLeadUser(leadUser);

        if (leadUser != null) {
            team.getMembers().forEach(m -> m.setTeamLead(m.getUser().getId().equals(leadUser.getId())));
            boolean leadAlreadyMember = team.getMembers().stream()
                    .anyMatch(m -> m.getUser().getId().equals(leadUser.getId()));
            if (!leadAlreadyMember) {
                team.getMembers().add(TeamMember.builder()
                        .team(team)
                        .user(leadUser)
                        .teamLead(true)
                        .build());
            }
        }

        Team saved = teamRepository.save(team);
        return teamMapper.toTeamResponse(saved);
    }

    @Override
    @Transactional
    public TeamResponse addTeamMember(UUID teamId, AddTeamMemberRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Team team = teamRepository.findByIdAndOrganizationId(teamId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));

        if (teamMemberRepository.existsByTeamIdAndUserId(teamId, request.getUserId())) {
            throw new DuplicateResourceException("TeamMember", "userId", request.getUserId());
        }

        User user = resolveActiveOrgUser(request.getUserId(), orgId);

        if (request.isTeamLead()) {
            team.getMembers().forEach(m -> m.setTeamLead(false));
            team.setLeadUser(user);
        }

        TeamMember member = TeamMember.builder()
                .team(team)
                .user(user)
                .teamLead(request.isTeamLead())
                .build();

        team.getMembers().add(member);
        Team saved = teamRepository.save(team);
        return teamMapper.toTeamResponse(saved);
    }

    @Override
    @Transactional
    public TeamResponse removeTeamMember(UUID teamId, UUID userId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Team team = teamRepository.findByIdAndOrganizationId(teamId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Team", "id", teamId));

        TeamMember existing = teamMemberRepository.findByTeamIdAndUserId(teamId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("TeamMember", "userId", userId));

        if (team.getLeadUser() != null && team.getLeadUser().getId().equals(userId)) {
            team.setLeadUser(null);
        }

        team.getMembers().remove(existing);
        Team saved = teamRepository.save(team);
        return teamMapper.toTeamResponse(saved);
    }

    private User resolveActiveOrgUser(UUID userId, UUID orgId) {
        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new BusinessRuleException(
                        "BR-001",
                        "User does not belong to this organization"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "BR-012",
                    "Only ACTIVE organization members can be added to a team");
        }
        return user;
    }
}