package com.sumpositive.ticket.service;

import com.sumpositive.accesscontrol.repository.UserOrgRoleRepository;
import com.sumpositive.accesscontrol.service.PermissionEvaluatorService;
import com.sumpositive.accesscontrol.entity.Role;
import com.sumpositive.accesscontrol.entity.UserOrgRole;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.exception.BusinessRuleException;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.project.entity.Project;
import com.sumpositive.project.entity.ProjectMember;
import com.sumpositive.project.repository.ProjectMemberRepository;
import com.sumpositive.project.repository.ProjectRepository;
import com.sumpositive.ticket.dto.request.ChangeTicketStatusRequest;
import com.sumpositive.ticket.entity.Ticket;
import com.sumpositive.ticket.mapper.TicketMapper;
import com.sumpositive.ticket.repository.TicketAttachmentRepository;
import com.sumpositive.ticket.repository.TicketCommentRepository;
import com.sumpositive.ticket.repository.TicketRepository;
import com.sumpositive.ticket.repository.TicketWatcherRepository;
import com.sumpositive.user.entity.User;
import com.sumpositive.user.repository.UserRepository;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class TicketDeleteAuthorizationTest {

    @Test
    void allowsProjectAdminToDeleteTicket() {
        var fixture = new Fixture("PROJECT_ADMIN", null);

        fixture.delete();

        assertTrue(fixture.ticket.isDeleted());
        verify(fixture.ticketRepository).save(fixture.ticket);
    }

    @Test
    void allowsProjectManagerToDeleteTicket() {
        var fixture = new Fixture("PROJECT_MANAGER", null);

        fixture.delete();

        assertTrue(fixture.ticket.isDeleted());
    }

    @Test
    void allowsOrganizationAdminToDeleteTicketWithoutProjectMembership() {
        var fixture = new Fixture(null, "ORG_ADMIN");

        fixture.delete();

        assertTrue(fixture.ticket.isDeleted());
    }

    @Test
    void rejectsOtherProjectRolesFromDeletingTicket() {
        var fixture = new Fixture("DEVELOPER", null);

        assertThrows(BusinessRuleException.class, fixture::delete);
    }

    @Test
    void allowsTicketAssigneeToChangeStatusWithoutProjectStatusPermission() {
        var fixture = new Fixture("DEVELOPER", null);
        fixture.ticket.setAssignee(User.builder().id(fixture.userId).build());
        when(fixture.projectMemberRepository.existsByProjectIdAndUserId(
                fixture.ticket.getProject().getId(), fixture.userId)).thenReturn(true);
        when(fixture.ticketRepository.save(fixture.ticket)).thenReturn(fixture.ticket);

        fixture.changeStatus();

        assertTrue(fixture.ticket.getStatus() == TicketStatus.IN_PROGRESS);
        verify(fixture.ticketRepository).save(fixture.ticket);
    }

    @Test
    void rejectsUnassignedProjectMemberWithoutStatusPermission() {
        var fixture = new Fixture("DEVELOPER", null);
        when(fixture.projectMemberRepository.existsByProjectIdAndUserId(
                fixture.ticket.getProject().getId(), fixture.userId)).thenReturn(true);

        assertThrows(BusinessRuleException.class, fixture::changeStatus);
    }

    private static class Fixture {
        private final UUID organizationId = UUID.randomUUID();
        private final UUID userId = UUID.randomUUID();
        private final UUID ticketId = UUID.randomUUID();
        private final TicketRepository ticketRepository = mock(TicketRepository.class);
        private final ProjectMemberRepository projectMemberRepository = mock(ProjectMemberRepository.class);
        private final UserOrgRoleRepository userOrgRoleRepository = mock(UserOrgRoleRepository.class);
        private final PermissionEvaluatorService permissionEvaluator = mock(PermissionEvaluatorService.class);
        private final Ticket ticket;
        private final TicketServiceImpl service;

        private Fixture(String projectRole, String organizationRole) {
            Project project = Project.builder().id(UUID.randomUUID()).status(ProjectStatus.ACTIVE).build();
            ticket = Ticket.builder().id(ticketId).project(project).ticketKey("TEST-1").deleted(false).build();
            when(ticketRepository.findByIdAndOrganizationIdAndDeletedFalse(ticketId, organizationId))
                    .thenReturn(Optional.of(ticket));
            if (projectRole != null) {
                when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), userId))
                        .thenReturn(Optional.of(ProjectMember.builder().projectRole(projectRole).build()));
            } else {
                when(projectMemberRepository.findByProjectIdAndUserId(project.getId(), userId))
                        .thenReturn(Optional.empty());
            }
            when(userOrgRoleRepository.findByOrganizationIdAndUserIdWithPermissions(organizationId, userId))
                    .thenReturn(organizationRole == null
                            ? Optional.empty()
                            : Optional.of(UserOrgRole.builder().role(Role.builder().roleCode(organizationRole).build()).build()));

            service = new TicketServiceImpl(
                    ticketRepository,
                    mock(TicketCommentRepository.class),
                    mock(TicketAttachmentRepository.class),
                    mock(TicketWatcherRepository.class),
                    mock(ProjectRepository.class),
                    projectMemberRepository,
                    userOrgRoleRepository,
                    permissionEvaluator,
                    mock(UserRepository.class),
                    mock(TicketMapper.class));
        }

        private void changeStatus() {
            when(ticketRepository.findByIdAndOrganizationIdWithDetails(ticketId, organizationId))
                    .thenReturn(Optional.of(ticket));
            try (var securityContext = mockStatic(SecurityContextUtil.class)) {
                securityContext.when(SecurityContextUtil::requireCurrentOrganizationId).thenReturn(organizationId);
                securityContext.when(SecurityContextUtil::requireCurrentUserId).thenReturn(userId);
                service.changeTicketStatus(ticketId, ChangeTicketStatusRequest.builder()
                        .status(TicketStatus.IN_PROGRESS)
                        .build());
            }
        }

        private void delete() {
            try (var securityContext = mockStatic(SecurityContextUtil.class)) {
                securityContext.when(SecurityContextUtil::requireCurrentOrganizationId).thenReturn(organizationId);
                securityContext.when(SecurityContextUtil::requireCurrentUserId).thenReturn(userId);
                service.deleteTicket(ticketId);
            }
        }
    }
}
