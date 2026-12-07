package com.sumpositive.project.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectStatus;
import com.sumpositive.common.enums.TicketPriority;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ProjectCardResponse {

    private UUID id;
    private String name;
    private String projectKey;
    private String description;
    private ProjectStatus status;
    private TicketPriority defaultPriority;
    private UUID departmentId;
    private String departmentName;
    private UUID leadUserId;
    private String leadFullName;
    private ProjectRoleType currentUserRole;
    private long membersCount;
    private long openTicketsCount;
    private long totalTicketsCount;
    private LocalDate startDate;
    private LocalDate targetEndDate;
    private Instant updatedAt;
}