package com.sumpositive.ticket.service;

import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.common.constants.PermissionCodes;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import com.sumpositive.common.enums.TicketType;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.dto.request.CreateTicketRequest;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.mapper.TicketMapper;
import com.sumpositive.ticket.repository.TicketAttachmentRepository;
import com.sumpositive.ticket.repository.TicketCommentRepository;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.ticket.repository.TicketWatcherRepository;
import com.sumpositive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketProjectAuthorizationTest {

    private final UUID organizationId = UUID.randomUUID();
    private final UUID userId = UUID.randomUUID();
    private final UUID projectId = UUID.randomUUID();
    private final TicketRepository ticketRepository = mock(TicketRepository.class);
    private final ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
    private final ProjectRepository projectRepository = mock(ProjectRepository.class);
    private final PermissionEvaluatorService permissionEvaluator = mock(PermissionEvaluatorService.class);
    private final TicketServiceImpl service = new TicketServiceImpl(
            ticketRepository,
            mock(TicketCommentRepository.class),
            mock(TicketAttachmentRepository.class),
            mock(TicketWatcherRepository.class),
            projectRepository,
            projectMemberRepository,
            mock(UserOrgRoleRepository.class),
            permissionEvaluator,
            mock(UserRepository.class),
            mock(TicketMapper.class));

    @Test
    void deniesTicketCreationWhenUserHasNoAssignedProjectPermission() {
        when(projectRepository.findByIdAndOrganizationIdForUpdate(projectId, organizationId))
                .thenReturn(Optional.of(Project.builder().id(projectId).status(ProjectStatus.ACTIVE).build()));
        when(permissionEvaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_CREATE))
                .thenReturn(false);

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            setCurrentUser(securityContext);

            assertThrows(AccessDeniedException.class, () -> service.createTicket(CreateTicketRequest.builder()
                    .projectId(projectId)
                    .type(TicketType.TASK)
                    .title("Create authorized work")
                    .priority(TicketPriority.MEDIUM)
                    .build()));
        }

        verify(ticketRepository, never()).save(org.mockito.ArgumentMatchers.any(Ticket.class));
    }

    @Test
    void deniesTicketListWhenRequestedProjectIsNotAssignedWithViewPermission() {
        when(projectMemberRepository.findAllByUserIdAndProjectOrganizationId(userId, organizationId))
                .thenReturn(List.of());

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            setCurrentUser(securityContext);

            assertThrows(AccessDeniedException.class, () -> service.getTickets(
                    projectId, null, null, null, null, null, null, false, false, PageRequest.of(0, 20)));
        }

        verify(ticketRepository, never()).findAll(
                org.mockito.ArgumentMatchers.any(org.springframework.data.jpa.domain.Specification.class),
                org.mockito.ArgumentMatchers.any(PageRequest.class));
    }

    @Test
    void deniesTicketDetailsWhenProjectRoleDoesNotGrantTicketView() {
        UUID ticketId = UUID.randomUUID();
        Project project = Project.builder().id(projectId).status(ProjectStatus.ACTIVE).build();
        when(ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, organizationId))
                .thenReturn(Optional.of(Ticket.builder().id(ticketId).project(project).build()));
        when(permissionEvaluator.hasAssignedProjectPermission(userId, projectId, PermissionCodes.TICKET_VIEW))
                .thenReturn(false);

        try (var securityContext = mockStatic(SecurityContextUtil.class)) {
            setCurrentUser(securityContext);

            assertThrows(AccessDeniedException.class, () -> service.getTicketById(ticketId));
        }
    }

    private void setCurrentUser(org.mockito.MockedStatic<SecurityContextUtil> securityContext) {
        securityContext.when(SecurityContextUtil::requireCurrentOrganizationId).thenReturn(organizationId);
        securityContext.when(SecurityContextUtil::requireCurrentUserId).thenReturn(userId);
    }
}
