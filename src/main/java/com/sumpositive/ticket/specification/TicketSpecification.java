package com.sumpositive.ticket.specification;

import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.ticket.entity.Ticket;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class TicketSpecification {

    private TicketSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<Ticket> filterBy(
            UUID organizationId,
            Collection<UUID> accessibleProjectIds,
            UUID projectId,
            String search,
            TicketStatus status,
            TicketPriority priority,
            TicketType type,
            UUID assigneeId,
            UUID reporterId) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Tenant isolation and exclude soft-deleted tickets
            predicates.add(criteriaBuilder.equal(root.get("organization").get("id"), organizationId));
            predicates.add(criteriaBuilder.isFalse(root.get("deleted")));

            if (accessibleProjectIds == null || accessibleProjectIds.isEmpty()) {
                predicates.add(criteriaBuilder.disjunction());
            } else {
                predicates.add(root.get("project").get("id").in(accessibleProjectIds));
            }

            if (projectId != null) {
                predicates.add(criteriaBuilder.equal(root.get("project").get("id"), projectId));
            }

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (priority != null) {
                predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            }

            if (type != null) {
                predicates.add(criteriaBuilder.equal(root.get("type"), type));
            }

            if (assigneeId != null) {
                predicates.add(criteriaBuilder.equal(root.get("assignee").get("id"), assigneeId));
            }

            if (reporterId != null) {
                predicates.add(criteriaBuilder.equal(root.get("reporter").get("id"), reporterId));
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate keyMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("ticketKey")), pattern);
                Predicate titleMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("title")), pattern);
                Predicate descMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern);
                predicates.add(criteriaBuilder.or(keyMatch, titleMatch, descMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}