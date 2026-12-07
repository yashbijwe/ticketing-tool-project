package com.sumpositive.organization.repository;

import com.sumpositive.organization.entity.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface TeamRepository extends JpaRepository<Team, UUID>, JpaSpecificationExecutor<Team> {

    List<Team> findAllByOrganizationIdOrderByNameAsc(UUID organizationId);

    List<Team> findAllByOrganizationIdAndDepartmentIdOrderByNameAsc(UUID organizationId, UUID departmentId);

    Optional<Team> findByIdAndOrganizationId(UUID id, UUID organizationId);

    boolean existsByOrganizationIdAndNameIgnoreCase(UUID organizationId, String name);

    boolean existsByOrganizationIdAndNameIgnoreCaseAndIdNot(UUID organizationId, String name, UUID id);

    long countByDepartmentId(UUID departmentId);
}