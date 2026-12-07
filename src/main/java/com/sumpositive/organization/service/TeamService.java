package com.sumpositive.organization.service;

import com.sumpositive.organization.dto.request.AddTeamMemberRequest;
import com.sumpositive.organization.dto.request.CreateTeamRequest;
import com.sumpositive.organization.dto.response.TeamResponse;

import java.util.List;
import java.util.UUID;

public interface TeamService {

    List<TeamResponse> getTeams(UUID departmentId, String search);

    TeamResponse getTeamById(UUID teamId);

    TeamResponse createTeam(CreateTeamRequest request);

    TeamResponse updateTeam(UUID teamId, CreateTeamRequest request);

    TeamResponse addTeamMember(UUID teamId, AddTeamMemberRequest request);

    TeamResponse removeTeamMember(UUID teamId, UUID userId);
}