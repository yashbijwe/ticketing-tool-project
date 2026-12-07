package com.sumpositive.project.service;

import com.sumpositive.project.dto.request.AddProjectMemberRequest;
import com.sumpositive.project.dto.request.UpdateProjectMemberRoleRequest;
import com.sumpositive.project.dto.response.ProjectMemberResponse;

import java.util.List;
import java.util.UUID;

public interface ProjectMemberService {

    List<ProjectMemberResponse> getProjectMembers(UUID projectId);

    ProjectMemberResponse addProjectMember(UUID projectId, AddProjectMemberRequest request);

    ProjectMemberResponse updateProjectMemberRole(
            UUID projectId,
            UUID userId,
            UpdateProjectMemberRoleRequest request);

    void removeProjectMember(UUID projectId, UUID userId);
}