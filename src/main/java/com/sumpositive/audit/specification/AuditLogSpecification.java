package com.sumpositive.audit.specification;

import com.sumpositive.audit.dto.request.AuditSearchRequest;
import com.sumpositive.audit.entity.AuditLog;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class AuditLogSpecification {

    private AuditLogSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<AuditLog> filterBy(UUID organizationId, AuditSearchRequest filter) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Tenant isolation: strictly restrict audit logs to the caller's organization
            predicates.add(criteriaBuilder.equal(root.get("organization").get("id"), organizationId));

            if (filter == null) {
                return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
            }

            if (StringUtils.hasText(filter.getEntityType())) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.upper(root.get("entityType")),
                        filter.getEntityType().trim().toUpperCase(Locale.ROOT)));
            }

            if (filter.getEntityId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("entityId"), filter.getEntityId()));
            }

            if (StringUtils.hasText(filter.getEntityKey())) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.upper(root.get("entityKey")),
                        filter.getEntityKey().trim().toUpperCase(Locale.ROOT)));
            }

            if (StringUtils.hasText(filter.getAction())) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.upper(root.get("action")),
                        filter.getAction().trim().toUpperCase(Locale.ROOT)));
            }

            if (filter.getActorUserId() != null) {
                predicates.add(criteriaBuilder.equal(root.get("actor").get("id"), filter.getActorUserId()));
            }

            if (filter.getFromTimestamp() != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(
                        root.get("createdAt"), filter.getFromTimestamp()));
            }

            if (filter.getToTimestamp() != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(
                        root.get("createdAt"), filter.getToTimestamp()));
            }

            if (StringUtils.hasText(filter.getSearch())) {
                String pattern = "%" + filter.getSearch().trim().toLowerCase(Locale.ROOT) + "%";
                Predicate keyMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("entityKey")), pattern);
                Predicate summaryMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("summary")), pattern);
                Predicate actionMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("action")), pattern);
                predicates.add(criteriaBuilder.or(keyMatch, summaryMatch, actionMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}