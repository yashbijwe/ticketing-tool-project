package com.sumpositive.platform.dto.response;

import com.sumpositive.common.enums.ProjectRoleType;
import com.sumpositive.common.enums.ProjectType;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlatformTemplateResponse {

    private UUID id;
    private String templateCode;
    private String name;
    private String description;
    private ProjectType projectType;
    private boolean active;
    private List<ProjectRoleType> defaultRoles;
    private List<TicketType> supportedTicketTypes;
    private List<TicketStatus> defaultWorkflowStatuses;
}