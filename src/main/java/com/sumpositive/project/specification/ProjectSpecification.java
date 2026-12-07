package com.sumpositive.project.specification;

import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class ProjectSpecification {

    private ProjectSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<Project> filterBy(
            UUID organizationId,
            UUID currentUserId,
            boolean canViewAllOrgProjects,
            String search,
            ProjectStatus status,
            UUID departmentId) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Tenant isolation: strictly restrict to the active organization
            predicates.add(criteriaBuilder.equal(root.get("organization").get("id"), organizationId));

            // BR-005: Non-admin users only see projects where they hold active membership
            if (!canViewAllOrgProjects) {
                Subquery<UUID> membershipSubquery = query.subquery(UUID.class);
                Root<ProjectMember> memberRoot = membershipSubquery.from(ProjectMember.class);
                membershipSubquery.select(memberRoot.get("project").get("id"))
                        .where(criteriaBuilder.equal(memberRoot.get("user").get("id"), currentUserId));
                predicates.add(root.get("id").in(membershipSubquery));
            }

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (departmentId != null) {
                predicates.add(criteriaBuilder.equal(root.get("department").get("id"), departmentId));
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate nameMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("name")), pattern);
                Predicate keyMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("projectKey")), pattern);
                Predicate descMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern);
                predicates.add(criteriaBuilder.or(nameMatch, keyMatch, descMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}