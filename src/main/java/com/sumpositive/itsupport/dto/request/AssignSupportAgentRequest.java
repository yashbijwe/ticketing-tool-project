package com.sumpositive.itsupport.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssignSupportAgentRequest {

    // Nullable to allow releasing an IT support request back to the unassigned queue
    private UUID agentUserId;
}