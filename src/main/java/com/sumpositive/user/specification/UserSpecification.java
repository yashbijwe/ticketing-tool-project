package com.sumpositive.user.specification;

import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.common.enums.OrgRoleType;
import com.sumpositive.common.enums.UserStatus;
import com.sumpositive.user.entity.User;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class UserSpecification {

    private UserSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<User> filterBy(
            UUID organizationId,
            String search,
            UUID departmentId,
            OrgRoleType role,
            UserStatus status) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            predicates.add(criteriaBuilder.equal(root.get("organization").get("id"), organizationId));

            if (departmentId != null) {
                predicates.add(criteriaBuilder.equal(root.get("department").get("id"), departmentId));
            }

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (role != null) {
                Subquery<UUID> roleSubquery = query.subquery(UUID.class);
                Root<UserOrgRole> assignmentRoot = roleSubquery.from(UserOrgRole.class);
                roleSubquery.select(assignmentRoot.get("user").get("id"))
                        .where(
                                criteriaBuilder.equal(assignmentRoot.get("organization").get("id"), organizationId),
                                criteriaBuilder.equal(assignmentRoot.get("role").get("roleCode"), role.name())
                        );
                predicates.add(root.get("id").in(roleSubquery));
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate nameMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("fullName")), pattern);
                Predicate emailMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("email")), pattern);
                Predicate titleMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("jobTitle")), pattern);
                predicates.add(criteriaBuilder.or(nameMatch, emailMatch, titleMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}