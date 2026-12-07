package com.sumpositive.platform.repository;

import com.sumpositive.common.enums.ProjectType;
import com.sumpositive.platform.entity.ProjectTemplate;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ProjectTemplateRepository extends JpaRepository<ProjectTemplate, UUID> {

    Optional<ProjectTemplate> findByTemplateCodeIgnoreCase(String templateCode);

    List<ProjectTemplate> findAllByActiveTrueOrderByNameAsc();

    List<ProjectTemplate> findAllByProjectTypeAndActiveTrue(ProjectType projectType);

    boolean existsByTemplateCodeIgnoreCase(String templateCode);

    long countByActiveTrue();
}