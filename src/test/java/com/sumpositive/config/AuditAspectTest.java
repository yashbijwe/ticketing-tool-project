package com.sumpositive.config;

import com.sumpositive.audit.service.AuditService;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.ticket.service.TicketServiceImpl;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AuditAspectTest {

    @Test
    void persistsTicketMutationAsOrganizationAuditEvent() {
        AuditService auditService = mock(AuditService.class);
        AuditAspect aspect = new AuditAspect(auditService);
        UUID organizationId = UUID.randomUUID();
        UUID ticketId = UUID.randomUUID();
        TicketDetailResponse ticket = TicketDetailResponse.builder()
                .id(ticketId)
                .ticketKey("NXT-101")
                .title("Update workspace")
                .build();
        Signature signature = mock(Signature.class);
        JoinPoint joinPoint = mock(JoinPoint.class);
        when(signature.getDeclaringType()).thenReturn(TicketServiceImpl.class);
        when(signature.getName()).thenReturn("createTicket");
        when(joinPoint.getSignature()).thenReturn(signature);
        when(joinPoint.getArgs()).thenReturn(new Object[0]);

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            securityContext.when(SecurityContextUtil::getCurrentOrganizationId).thenReturn(java.util.Optional.of(organizationId));

            aspect.logAuditableServiceMutation(joinPoint, ticket);
        }

        verify(auditService).recordEvent(
                eq(organizationId),
                eq("TICKET"),
                eq(ticketId),
                eq("NXT-101"),
                eq("TICKET_CREATED"),
                eq("Ticket NXT-101 created"),
                isNull(),
                anyMap());
    }
}
