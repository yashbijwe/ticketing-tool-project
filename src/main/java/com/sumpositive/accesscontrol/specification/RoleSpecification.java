package com.sumpositive.accesscontrol.specification;

import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.common.enums.RoleScope;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class RoleSpecification {

    private RoleSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<Role> filterBy(
            UUID organizationId,
            RoleScope scope,
            Boolean systemDefined,
            String search) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Match either global system-seeded roles (organization IS NULL) or org-scoped roles
            if (organizationId != null) {
                Predicate orgMatch = criteriaBuilder.equal(root.get("organization").get("id"), organizationId);
                Predicate globalMatch = criteriaBuilder.isNull(root.get("organization"));
                predicates.add(criteriaBuilder.or(orgMatch, globalMatch));
            } else {
                predicates.add(criteriaBuilder.isNull(root.get("organization")));
            }

            if (scope != null) {
                predicates.add(criteriaBuilder.equal(root.get("scope"), scope));
            }

            if (systemDefined != null) {
                predicates.add(criteriaBuilder.equal(root.get("systemDefined"), systemDefined));
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate codeMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("roleCode")), pattern);
                Predicate nameMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("displayName")), pattern);
                Predicate descMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern);
                predicates.add(criteriaBuilder.or(codeMatch, nameMatch, descMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}