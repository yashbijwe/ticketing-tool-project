package com.sumpositive.project.mapper;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.project.dto.response.ProjectCardResponse;
import com.sumpositive.project.dto.response.ProjectDetailResponse;
import com.sumpositive.project.dto.response.ProjectMemberResponse;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Component
public class ProjectMapper {

    public ProjectCardResponse toProjectCardResponse(
            Project project,
            ProjectRoleType currentUserRole,
            long membersCount,
            long openTicketsCount,
            long totalTicketsCount) {
        if (project == null) {
            return null;
        }
        return ProjectCardResponse.builder()
                .id(project.getId())
                .name(project.getName())
                .projectKey(project.getProjectKey())
                .description(project.getDescription())
                .status(project.getStatus())
                .defaultPriority(project.getDefaultPriority())
                .departmentId(project.getDepartment() != null ? project.getDepartment().getId() : null)
                .departmentName(project.getDepartment() != null ? project.getDepartment().getName() : null)
                .leadUserId(project.getLeadUser() != null ? project.getLeadUser().getId() : null)
                .leadFullName(project.getLeadUser() != null ? project.getLeadUser().getFullName() : null)
                .currentUserRole(currentUserRole)
                .membersCount(membersCount)
                .openTicketsCount(openTicketsCount)
                .totalTicketsCount(totalTicketsCount)
                .startDate(project.getStartDate())
                .targetEndDate(project.getTargetEndDate())
                .updatedAt(project.getUpdatedAt())
                .build();
    }

    public ProjectDetailResponse toProjectDetailResponse(
            Project project,
            ProjectRoleType currentUserRole,
            ProjectDetailResponse.TicketMetricsDto ticketMetrics) {
        if (project == null) {
            return null;
        }

        UUID leadId = project.getLeadUser() != null ? project.getLeadUser().getId() : null;

        List<ProjectMemberResponse> memberResponses = project.getMembers() == null
                ? List.of()
                : project.getMembers().stream()
                        .sorted(Comparator.comparing(
                                (ProjectMember m) -> m.getUser() != null ? m.getUser().getFullName() : "",
                                String.CASE_INSENSITIVE_ORDER))
                        .map(member -> toProjectMemberResponse(member, leadId))
                        .toList();

        return ProjectDetailResponse.builder()
                .id(project.getId())
                .organizationId(project.getOrganization() != null ? project.getOrganization().getId() : null)
                .name(project.getName())
                .projectKey(project.getProjectKey())
                .description(project.getDescription())
                .status(project.getStatus())
                .defaultPriority(project.getDefaultPriority())
                .departmentId(project.getDepartment() != null ? project.getDepartment().getId() : null)
                .departmentName(project.getDepartment() != null ? project.getDepartment().getName() : null)
                .templateId(project.getTemplate() != null ? project.getTemplate().getId() : null)
                .templateName(project.getTemplate() != null ? project.getTemplate().getName() : null)
                .leadUserId(leadId)
                .leadFullName(project.getLeadUser() != null ? project.getLeadUser().getFullName() : null)
                .leadEmail(project.getLeadUser() != null ? project.getLeadUser().getEmail() : null)
                .currentUserRole(currentUserRole)
                .ticketSequenceCounter(project.getTicketSequenceCounter())
                .ticketMetrics(ticketMetrics != null
                        ? ticketMetrics
                        : ProjectDetailResponse.TicketMetricsDto.builder().build())
                .members(memberResponses)
                .startDate(project.getStartDate())
                .targetEndDate(project.getTargetEndDate())
                .createdBy(project.getCreatedBy())
                .createdAt(project.getCreatedAt())
                .updatedAt(project.getUpdatedAt())
                .build();
    }

    public ProjectMemberResponse toProjectMemberResponse(ProjectMember member, UUID projectLeadUserId) {
        if (member == null) {
            return null;
        }
        User user = member.getUser();
        UUID userId = user != null ? user.getId() : null;
        boolean isLead = projectLeadUserId != null && projectLeadUserId.equals(userId);

        return ProjectMemberResponse.builder()
                .id(member.getId())
                .userId(userId)
                .fullName(user != null ? user.getFullName() : null)
                .email(user != null ? user.getEmail() : null)
                .jobTitle(user != null ? user.getJobTitle() : null)
                .departmentName(user != null && user.getDepartment() != null
                        ? user.getDepartment().getName()
                        : null)
                .userStatus(user != null ? user.getStatus() : null)
                .projectRole(member.getProjectRole())
                .projectLead(isLead)
                .assignedAt(member.getAssignedAt())
                .build();
    }
}