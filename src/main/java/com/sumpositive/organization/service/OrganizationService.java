
package com.sumpositive.organization.service;

import com.sumpositive.organization.dto.request.CreateDepartmentRequest;
import com.sumpositive.organization.dto.request.UpdateOrgSettingsRequest;
import com.sumpositive.organization.dto.request.UpdateOrganizationRequest;
import com.sumpositive.organization.dto.response.DepartmentResponse;
import com.sumpositive.organization.dto.response.OrganizationDetailResponse;

import java.util.List;
import java.util.UUID;

public interface OrganizationService {

    OrganizationDetailResponse getCurrentOrganization();

    OrganizationDetailResponse updateOrganizationProfile(UpdateOrganizationRequest request);

    OrganizationDetailResponse updateOrganizationSettings(UpdateOrgSettingsRequest request);

    List<DepartmentResponse> getDepartments(String search);

    DepartmentResponse getDepartmentById(UUID departmentId);

    DepartmentResponse createDepartment(CreateDepartmentRequest request);

    DepartmentResponse updateDepartment(UUID departmentId, CreateDepartmentRequest request);

    void deleteDepartment(UUID departmentId);
}
