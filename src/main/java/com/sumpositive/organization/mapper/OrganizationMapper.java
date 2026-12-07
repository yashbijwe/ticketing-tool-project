package com.sumpositive.organization.mapper;

import com.sumpositive.organization.dto.request.UpdateOrgSettingsRequest;
import com.sumpositive.organization.dto.request.UpdateOrganizationRequest;
import com.sumpositive.organization.dto.response.DepartmentResponse;
import com.sumpositive.organization.dto.response.OrganizationDetailResponse;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.entity.OrganizationSettings;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.NullValuePropertyMappingStrategy;

@Mapper(componentModel = "spring")
public interface OrganizationMapper {

    OrganizationDetailResponse toOrganizationDetailResponse(Organization organization);

    OrganizationDetailResponse.WorkspaceSettingsDto toWorkspaceSettingsDto(OrganizationSettings settings);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "primaryDomain", ignore = true)
    @Mapping(target = "active", ignore = true)
    @Mapping(target = "settings", ignore = true)
    @Mapping(target = "createdBy", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateOrganizationFromRequest(UpdateOrganizationRequest request, @MappingTarget Organization organization);

    @BeanMapping(nullValuePropertyMappingStrategy = NullValuePropertyMappingStrategy.IGNORE)
    @Mapping(target = "id", ignore = true)
    @Mapping(target = "organization", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateSettingsFromRequest(UpdateOrgSettingsRequest request, @MappingTarget OrganizationSettings settings);

    @Mapping(target = "headUserId", source = "department.headUser.id")
    @Mapping(target = "headFullName", source = "department.headUser.fullName")
    @Mapping(target = "teamsCount", source = "teamsCount")
    @Mapping(target = "membersCount", source = "membersCount")
    DepartmentResponse toDepartmentResponse(Department department, long teamsCount, long membersCount);
}