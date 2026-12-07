package com.sumpositive.project.service;

import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.response.PagedResponse;
import com.sumpositive.project.dto.request.CreateProjectRequest;
import com.sumpositive.project.dto.request.UpdateProjectRequest;
import com.sumpositive.project.dto.response.ProjectCardResponse;
import com.sumpositive.project.dto.response.ProjectDetailResponse;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface ProjectService {

    PagedResponse<ProjectCardResponse> getProjects(
            String search,
            ProjectStatus status,
            UUID departmentId,
            Pageable pageable);

    ProjectDetailResponse getProjectById(UUID projectId);

    ProjectDetailResponse createProject(CreateProjectRequest request);

    ProjectDetailResponse updateProject(UUID projectId, UpdateProjectRequest request);

    ProjectDetailResponse archiveProject(UUID projectId);

    ProjectDetailResponse restoreProject(UUID projectId);
}