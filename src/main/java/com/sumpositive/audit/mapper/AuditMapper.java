package com.sumpositive.audit.mapper;

import com.sumpositive.audit.dto.response.AuditLogResponse;
import com.sumpositive.audit.entity.AuditLog;
import com.sumpositive.user.entity.User;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.LinkedHashMap;

@Component
public class AuditMapper {

    public AuditLogResponse toResponse(AuditLog auditLog) {
        if (auditLog == null) {
            return null;
        }

        return AuditLogResponse.builder()
                .id(auditLog.getId())
                .organizationId(auditLog.getOrganization() != null ? auditLog.getOrganization().getId() : null)
                .entityType(auditLog.getEntityType())
                .entityId(auditLog.getEntityId())
                .entityKey(auditLog.getEntityKey())
                .action(auditLog.getAction())
                .summary(auditLog.getSummary())
                .actor(toActorBriefDto(auditLog.getActor()))
                .ipAddress(auditLog.getIpAddress())
                .userAgent(auditLog.getUserAgent())
                .oldValues(auditLog.getOldValues() != null
                        ? new LinkedHashMap<>(auditLog.getOldValues())
                        : Collections.emptyMap())
                .newValues(auditLog.getNewValues() != null
                        ? new LinkedHashMap<>(auditLog.getNewValues())
                        : Collections.emptyMap())
                .createdAt(auditLog.getCreatedAt())
                .build();
    }

    public AuditLogResponse.ActorBriefDto toActorBriefDto(User actor) {
        if (actor == null) {
            return null;
        }
        return AuditLogResponse.ActorBriefDto.builder()
                .id(actor.getId())
                .fullName(actor.getFullName())
                .email(actor.getEmail())
                .build();
    }
}