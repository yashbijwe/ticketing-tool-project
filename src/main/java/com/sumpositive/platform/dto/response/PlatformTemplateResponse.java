package com.sumpositive.platform.dto.response;

import java.util.List;
import java.util.UUID;

import com.sumpositive.common.enums.ProjectType;
import com.sumpositive.common.enums.TicketStatus;
import com.sumpositive.common.enums.TicketType;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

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
    private List<String> defaultRoles;
    private List<TicketType> supportedTicketTypes;
    private List<TicketStatus> defaultWorkflowStatuses;
}