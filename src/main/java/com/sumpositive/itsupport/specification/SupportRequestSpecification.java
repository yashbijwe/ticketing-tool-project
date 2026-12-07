package com.sumpositive.itsupport.specification;

import com.sumpositive.common.enums.SupportStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.itsupport.entity.SupportRequest;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.util.StringUtils;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public final class SupportRequestSpecification {

    private static final List<SupportStatus> ACTIVE_QUEUE_STATUSES = List.of(
            SupportStatus.OPEN,
            SupportStatus.ASSIGNED,
            SupportStatus.IN_PROGRESS,
            SupportStatus.WAITING_FOR_USER,
            SupportStatus.ESCALATED
    );

    private SupportRequestSpecification() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    public static Specification<SupportRequest> filterBy(
            UUID organizationId,
            UUID currentUserId,
            boolean isSupportAgent,
            String search,
            SupportStatus status,
            TicketPriority priority,
            String category,
            UUID assignedAgentId,
            boolean unassignedOnly,
            boolean slaBreachedOnly) {
        return (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            // Tenant isolation: strictly restrict to the active organization
            predicates.add(criteriaBuilder.equal(root.get("organization").get("id"), organizationId));

            // Standard employees only see support requests they submitted
            if (!isSupportAgent) {
                predicates.add(criteriaBuilder.equal(root.get("requester").get("id"), currentUserId));
            }

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }

            if (priority != null) {
                predicates.add(criteriaBuilder.equal(root.get("priority"), priority));
            }

            if (StringUtils.hasText(category)) {
                predicates.add(criteriaBuilder.equal(
                        criteriaBuilder.upper(root.get("category")),
                        category.trim().toUpperCase(Locale.ROOT)));
            }

            if (unassignedOnly) {
                predicates.add(criteriaBuilder.isNull(root.get("assignedAgent")));
            } else if (assignedAgentId != null) {
                predicates.add(criteriaBuilder.equal(root.get("assignedAgent").get("id"), assignedAgentId));
            }

            if (slaBreachedOnly) {
                predicates.add(criteriaBuilder.isNotNull(root.get("slaDueAt")));
                predicates.add(root.get("status").in(ACTIVE_QUEUE_STATUSES));
                predicates.add(criteriaBuilder.lessThan(root.get("slaDueAt"), Instant.now()));
            }

            if (StringUtils.hasText(search)) {
                String pattern = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
                Predicate numberMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("requestNumber")), pattern);
                Predicate subjectMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("subject")), pattern);
                Predicate descMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("description")), pattern);
                Predicate assetMatch = criteriaBuilder.like(criteriaBuilder.lower(root.get("assetTag")), pattern);
                predicates.add(criteriaBuilder.or(numberMatch, subjectMatch, descMatch, assetMatch));
            }

            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };
    }
}