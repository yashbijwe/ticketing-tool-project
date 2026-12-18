package com.sumpositive.config;

import com.sumpositive.accesscontrol.dto.request.AssignOrgRoleRequest;
import com.sumpositive.accesscontrol.dto.request.AssignProjectRoleRequest;
import com.sumpositive.accesscontrol.dto.request.UpdateRolePermissionsRequest;
import com.sumpositive.accesscontrol.dto.response.RoleMatrixResponse;
import com.sumpositive.audit.service.AuditService;
import com.sumpositive.common.util.SecurityContextUtil;
import com.sumpositive.itsupport.dto.response.SupportRequestDetailResponse;
import com.sumpositive.organization.dto.response.DepartmentResponse;
import com.sumpositive.organization.dto.response.TeamResponse;
import com.sumpositive.project.dto.response.ProjectDetailResponse;
import com.sumpositive.project.dto.response.ProjectMemberResponse;
import com.sumpositive.ticket.dto.response.TicketCommentResponse;
import com.sumpositive.ticket.dto.response.TicketDetailResponse;
import com.sumpositive.user.dto.response.UserDetailResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.annotation.AfterReturning;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Aspect
@Component
@RequiredArgsConstructor
public class AuditAspect {

    private final AuditService auditService;

    @AfterReturning(
            pointcut = "execution(* com.sumpositive..service.*ServiceImpl.create*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.update*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.assign*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.change*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.deactivate*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.resolve*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.add*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.remove*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.revoke*(..)) || " +
                       "execution(* com.sumpositive..service.*ServiceImpl.delete*(..))",
            returning = "result")
    public void logAuditableServiceMutation(JoinPoint joinPoint, Object result) {
        AuditRecord record = toAuditRecord(joinPoint, result);
        if (record == null) {
            return;
        }

        UUID organizationId = SecurityContextUtil.getCurrentOrganizationId().orElse(null);
        if (organizationId == null) {
            log.warn("Skipped audit event without an organization: {}", record.summary());
            return;
        }

        auditService.recordEvent(
                organizationId,
                record.entityType(),
                record.entityId(),
                record.entityKey(),
                record.action(),
                record.summary(),
                null,
                record.newValues());
    }

    private AuditRecord toAuditRecord(JoinPoint joinPoint, Object result) {
        String serviceName = joinPoint.getSignature().getDeclaringType().getSimpleName();
        String methodName = joinPoint.getSignature().getName();
        Object[] args = joinPoint.getArgs();

        if (result instanceof TicketDetailResponse ticket) {
            String action = switch (methodName) {
                case "createTicket" -> "TICKET_CREATED";
                case "changeTicketStatus" -> "TICKET_STATUS_CHANGED";
                case "assignTicket" -> "TICKET_ASSIGNED";
                case "updateTicket" -> "TICKET_UPDATED";
                default -> null;
            };
            if (action == null) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "title", ticket.getTitle());
            put(values, "status", ticket.getStatus());
            put(values, "priority", ticket.getPriority());
            return record("TICKET", ticket.getId(), ticket.getTicketKey(), action,
                    "Ticket " + ticket.getTicketKey() + " " + actionLabel(action), values);
        }

        if (result instanceof TicketCommentResponse comment && "addComment".equals(methodName)) {
            return record("TICKET", comment.getTicketId(), comment.getTicketId().toString(),
                    "TICKET_COMMENT_ADDED", "Comment added to ticket " + comment.getTicketId(),
                    Map.<String, Object>of("internalNote", Boolean.toString(comment.isInternalNote())));
        }

        if (result instanceof ProjectDetailResponse project) {
            String action = switch (methodName) {
                case "createProject" -> "PROJECT_CREATED";
                case "updateProject" -> "PROJECT_UPDATED";
                default -> null;
            };
            if (action == null) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "name", project.getName());
            put(values, "status", project.getStatus());
            return record("PROJECT", project.getId(), project.getProjectKey(), action,
                    "Project " + project.getProjectKey() + " " + actionLabel(action), values);
        }

        if (result instanceof ProjectMemberResponse member) {
            String action = switch (methodName) {
                case "addProjectMember" -> "PROJECT_MEMBER_ADDED";
                case "updateProjectMemberRole" -> "PROJECT_ROLE_CHANGED";
                default -> null;
            };
            if (action == null) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "projectRole", member.getProjectRole());
            put(values, "memberName", member.getFullName());
            return record("PROJECT_MEMBER", member.getId(), member.getEmail(), action,
                    "Project member " + member.getFullName() + " " + actionLabel(action), values);
        }

        if (result instanceof SupportRequestDetailResponse request) {
            String action = switch (methodName) {
                case "createSupportRequest" -> "SUPPORT_REQUEST_CREATED";
                case "assignSupportAgent" -> "SUPPORT_REQUEST_ASSIGNED";
                case "updateSupportStatus" -> "SUPPORT_STATUS_CHANGED";
                case "resolveSupportRequest" -> "SUPPORT_REQUEST_RESOLVED";
                default -> null;
            };
            if (action == null) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "subject", request.getSubject());
            put(values, "status", request.getStatus());
            put(values, "priority", request.getPriority());
            return record("SUPPORT_REQUEST", request.getId(), request.getRequestNumber(), action,
                    "Support request " + request.getRequestNumber() + " " + actionLabel(action), values);
        }

        if (result instanceof UserDetailResponse user) {
            String action = switch (methodName) {
                case "updateUserProfile" -> "USER_UPDATED";
                case "changeUserStatus" -> "USER_STATUS_CHANGED";
                default -> null;
            };
            if (action == null) return null;
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "fullName", user.getFullName());
            put(values, "status", user.getStatus());
            return record("USER", user.getId(), user.getEmail(), action,
                    "User " + user.getEmail() + " " + actionLabel(action), values);
        }

        if (result instanceof DepartmentResponse department) {
            String action = switch (methodName) {
                case "createDepartment" -> "DEPARTMENT_CREATED";
                case "updateDepartment" -> "DEPARTMENT_UPDATED";
                default -> null;
            };
            if (action == null) return null;
            return record("DEPARTMENT", department.getId(), department.getName(), action,
                    "Department " + department.getName() + " " + actionLabel(action),
                    Map.<String, Object>of("name", department.getName()));
        }

        if (result instanceof TeamResponse team) {
            String action = switch (methodName) {
                case "createTeam" -> "TEAM_CREATED";
                case "updateTeam" -> "TEAM_UPDATED";
                default -> null;
            };
            if (action == null) return null;
            return record("TEAM", team.getId(), team.getName(), action,
                    "Team " + team.getName() + " " + actionLabel(action),
                    Map.<String, Object>of("name", team.getName()));
        }

        if (result instanceof RoleMatrixResponse matrix && "updateOrganizationRolePermissions".equals(methodName)) {
            String roleCode = args.length > 0 ? args[0].toString() : "unknown";
            Map<String, Object> values = new LinkedHashMap<>();
            if (args.length > 1 && args[1] instanceof UpdateRolePermissionsRequest request) {
                put(values, "roleCode", roleCode);
                put(values, "permissions", request.getPermissions());
            }
            return record("ROLE", matrix.getOrganizationId(), roleCode, "ORG_ROLE_PERMISSIONS_UPDATED",
                    "Permissions updated for organization role " + roleCode, values);
        }

        if (result == null && "AccessControlServiceImpl".equals(serviceName)
                && "assignProjectRole".equals(methodName) && args.length >= 2
                && args[0] instanceof UUID projectId && args[1] instanceof AssignProjectRoleRequest request) {
            Map<String, Object> values = new LinkedHashMap<>();
            put(values, "projectId", projectId);
            put(values, "projectRole", request.getProjectRole());
            return record("PROJECT_MEMBER", request.getUserId(), projectId.toString(), "PROJECT_ROLE_CHANGED",
                    "Project role assigned to user " + request.getUserId(), values);
        }

        if (result == null && "AccessControlServiceImpl".equals(serviceName)
                && "revokeProjectRole".equals(methodName) && args.length >= 2
                && args[0] instanceof UUID projectId && args[1] instanceof UUID userId) {
            return record("PROJECT_MEMBER", userId, projectId.toString(), "PROJECT_MEMBER_REMOVED",
                    "User " + userId + " removed from project " + projectId,
                    Map.<String, Object>of("projectId", projectId.toString()));
        }

        if (result == null && "AccessControlServiceImpl".equals(serviceName)
                && "assignOrganizationRole".equals(methodName) && args.length >= 2
                && args[0] instanceof UUID userId && args[1] instanceof AssignOrgRoleRequest request) {
            return record("USER", userId, userId.toString(), "ORG_ROLE_ASSIGNED",
                    "Organization role assigned to user " + userId,
                    Map.<String, Object>of("organizationRole", request.getOrgRole().name()));
        }

        if (result == null && "ProjectMemberServiceImpl".equals(serviceName)
                && "removeProjectMember".equals(methodName) && args.length >= 2
                && args[0] instanceof UUID projectId && args[1] instanceof UUID userId) {
            return record("PROJECT_MEMBER", userId, projectId.toString(), "PROJECT_MEMBER_REMOVED",
                    "User " + userId + " removed from project " + projectId,
                    Map.<String, Object>of("projectId", projectId.toString()));
        }

        if (result == null && "TicketServiceImpl".equals(serviceName)
                && "deleteTicket".equals(methodName) && args.length > 0 && args[0] instanceof UUID ticketId) {
            return record("TICKET", ticketId, ticketId.toString(), "TICKET_DELETED",
                    "Ticket " + ticketId + " deleted", Map.of());
        }

        if (result == null && "TicketCollaborationServiceImpl".equals(serviceName)
                && "deleteComment".equals(methodName) && args.length > 0 && args[0] instanceof UUID ticketId) {
            return record("TICKET", ticketId, ticketId.toString(), "TICKET_COMMENT_DELETED",
                    "Comment deleted from ticket " + ticketId, Map.of());
        }

        return null;
    }

    private AuditRecord record(
            String entityType,
            UUID entityId,
            String entityKey,
            String action,
            String summary,
            Map<String, Object> values) {
        if (entityId == null || !StringUtils.hasText(summary)) {
            log.warn("Skipped audit event without entity information: {}", summary);
            return null;
        }
        return new AuditRecord(entityType, entityId, entityKey, action, summary, values);
    }

    private void put(Map<String, Object> values, String key, Object value) {
        if (value != null) {
            values.put(key, value.toString());
        }
    }

    private String actionLabel(String action) {
        return action.substring(action.indexOf('_') + 1).replace('_', ' ').toLowerCase();
    }

    private record AuditRecord(
            String entityType,
            UUID entityId,
            String entityKey,
            String action,
            String summary,
            Map<String, Object> newValues) {
    }
}
