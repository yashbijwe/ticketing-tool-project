package com.sumpositive.organization.repository;

import com.sumpositive.organization.entity.Organization;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface OrganizationRepository extends JpaRepository<Organization, UUID> {

    Optional<Organization> findByPrimaryDomainIgnoreCase(String primaryDomain);

    boolean existsByPrimaryDomainIgnoreCase(String primaryDomain);

    boolean existsByNameIgnoreCase(String name);

    long countByActiveTrue();

    List<Organization> findTop10ByOrderByCreatedAtDesc();

    @Query("SELECT o FROM Organization o LEFT JOIN FETCH o.settings WHERE o.id = :id")
    Optional<Organization> findByIdWithSettings(@Param("id") UUID id);
}