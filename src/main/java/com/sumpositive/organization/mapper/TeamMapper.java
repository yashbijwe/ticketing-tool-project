package com.sumpositive.organization.mapper;

import com.sumpositive.organization.dto.response.TeamResponse;
import com.sumpositive.organization.entity.Team;
import com.sumpositive.organization.entity.TeamMember;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import java.util.List;

@Mapper(componentModel = "spring")
public interface TeamMapper {

    @Mapping(target = "departmentId", source = "department.id")
    @Mapping(target = "departmentName", source = "department.name")
    @Mapping(target = "leadUserId", source = "leadUser.id")
    @Mapping(target = "leadFullName", source = "leadUser.fullName")
    @Mapping(target = "membersCount", expression = "java(team.getMembers() != null ? team.getMembers().size() : 0)")
    @Mapping(target = "members", source = "members")
    TeamResponse toTeamResponse(Team team);

    List<TeamResponse> toTeamResponseList(List<Team> teams);

    @Mapping(target = "userId", source = "user.id")
    @Mapping(target = "fullName", source = "user.fullName")
    @Mapping(target = "email", source = "user.email")
    @Mapping(target = "roleLabel", expression = "java(member.isTeamLead() ? \"Lead\" : \"Member\")")
    TeamResponse.TeamMemberSummaryDto toTeamMemberSummaryDto(TeamMember member);

    List<TeamResponse.TeamMemberSummaryDto> toTeamMemberSummaryDtoList(List<TeamMember> members);
}