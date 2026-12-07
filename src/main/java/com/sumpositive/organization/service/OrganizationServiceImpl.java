package com.sumpositive.organization.service;

import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.exception.DuplicateResourceException;
import com.sumpositive.common.exception.ResourceNotFoundException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.organization.dto.request.CreateDepartmentRequest;
import com.sumpositive.organization.dto.request.UpdateOrgSettingsRequest;
import com.sumpositive.organization.dto.request.UpdateOrganizationRequest;
import com.sumpositive.organization.dto.response.DepartmentResponse;
import com.sumpositive.organization.dto.response.OrganizationDetailResponse;
import com.sumpositive.organization.entity.Department;
import com.sumpositive.organization.entity.Organization;
import com.sumpositive.organization.entity.OrganizationSettings;
import com.sumpositive.organization.mapper.OrganizationMapper;
import com.sumpositive.organization.repository.DepartmentRepository;
import com.sumpositive.organization.repository.OrganizationRepository;
import com.sumpositive.organization.repository.OrganizationSettingsRepository;
import com.sumpositive.organization.repository.TeamMemberRepository;
import com.sumpositive.organization.repository.TeamRepository;
import com.sumpositive.organization.specification.DepartmentSpecification;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class OrganizationServiceImpl implements OrganizationService {

    private final OrganizationRepository organizationRepository;
    private final OrganizationSettingsRepository organizationSettingsRepository;
    private final DepartmentRepository departmentRepository;
    private final TeamRepository teamRepository;
    private final TeamMemberRepository teamMemberRepository;
    private final UserRepository userRepository;
    private final OrganizationMapper organizationMapper;

    @Override
    public OrganizationDetailResponse getCurrentOrganization() {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Organization organization = organizationRepository.findByIdWithSettings(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));
        return organizationMapper.toOrganizationDetailResponse(organization);
    }

    @Override
    @Transactional
    public OrganizationDetailResponse updateOrganizationProfile(UpdateOrganizationRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Organization organization = organizationRepository.findByIdWithSettings(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        organizationMapper.updateOrganizationFromRequest(request, organization);
        Organization saved = organizationRepository.save(organization);
        return organizationMapper.toOrganizationDetailResponse(saved);
    }

    @Override
    @Transactional
    public OrganizationDetailResponse updateOrganizationSettings(UpdateOrgSettingsRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Organization organization = organizationRepository.findByIdWithSettings(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        OrganizationSettings settings = organization.getSettings();
        if (settings == null) {
            settings = OrganizationSettings.builder()
                    .organization(organization)
                    .build();
            organization.setSettings(settings);
        }

        organizationMapper.updateSettingsFromRequest(request, settings);
        organizationSettingsRepository.save(settings);
        return organizationMapper.toOrganizationDetailResponse(organization);
    }

    @Override
    public List<DepartmentResponse> getDepartments(String search) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        List<Department> departments = departmentRepository.findAll(
                DepartmentSpecification.filterBy(orgId, search),
                Sort.by(Sort.Direction.ASC, "name"));

        return departments.stream()
                .map(this::mapDepartmentWithCounts)
                .toList();
    }

    @Override
    public DepartmentResponse getDepartmentById(UUID departmentId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Department department = departmentRepository.findByIdAndOrganizationId(departmentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));
        return mapDepartmentWithCounts(department);
    }

    @Override
    @Transactional
    public DepartmentResponse createDepartment(CreateDepartmentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        String trimmedName = request.getName().trim();

        if (departmentRepository.existsByOrganizationIdAndNameIgnoreCase(orgId, trimmedName)) {
            throw new DuplicateResourceException("Department", "name", trimmedName);
        }

        Organization organization = organizationRepository.findById(orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Organization", "id", orgId));

        User headUser = resolveEligibleOrgUser(request.getHeadUserId(), orgId);

        Department department = Department.builder()
                .organization(organization)
                .name(trimmedName)
                .description(request.getDescription())
                .headUser(headUser)
                .build();

        Department saved = departmentRepository.save(department);
        return mapDepartmentWithCounts(saved);
    }

    @Override
    @Transactional
    public DepartmentResponse updateDepartment(UUID departmentId, CreateDepartmentRequest request) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Department department = departmentRepository.findByIdAndOrganizationId(departmentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));

        String trimmedName = request.getName().trim();
        if (departmentRepository.existsByOrganizationIdAndNameIgnoreCaseAndIdNot(orgId, trimmedName, departmentId)) {
            throw new DuplicateResourceException("Department", "name", trimmedName);
        }

        User headUser = resolveEligibleOrgUser(request.getHeadUserId(), orgId);

        department.setName(trimmedName);
        department.setDescription(request.getDescription());
        department.setHeadUser(headUser);

        Department saved = departmentRepository.save(department);
        return mapDepartmentWithCounts(saved);
    }

    @Override
    @Transactional
    public void deleteDepartment(UUID departmentId) {
        UUID orgId = SecurityContextUtil.requireCurrentOrganizationId();
        Department department = departmentRepository.findByIdAndOrganizationId(departmentId, orgId)
                .orElseThrow(() -> new ResourceNotFoundException("Department", "id", departmentId));

        long existingTeams = teamRepository.countByDepartmentId(departmentId);
        if (existingTeams > 0) {
            throw new BusinessRuleException(
                    "ORG-003",
                    "Cannot delete department while it still has " + existingTeams + " active team(s)");
        }

        departmentRepository.delete(department);
    }

    private DepartmentResponse mapDepartmentWithCounts(Department department) {
        long teamsCount = teamRepository.countByDepartmentId(department.getId());
        long membersCount = teamMemberRepository.countDistinctMembersByDepartmentId(department.getId());
        return organizationMapper.toDepartmentResponse(department, teamsCount, membersCount);
    }

    private User resolveEligibleOrgUser(UUID userId, UUID orgId) {
        if (userId == null) {
            return null;
        }
        User user = userRepository.findByIdAndOrganizationId(userId, orgId)
                .orElseThrow(() -> new BusinessRuleException(
                        "BR-001",
                        "Selected user does not belong to this organization"));
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new BusinessRuleException(
                    "BR-012",
                    "Selected user must be ACTIVE to be assigned as department head");
        }
        return user;
    }
}