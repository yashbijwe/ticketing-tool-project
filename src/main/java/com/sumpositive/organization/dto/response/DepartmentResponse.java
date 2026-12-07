package com.sumpositive.organization.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DepartmentResponse {

    private UUID id;
    private String name;
    private String description;
    private UUID headUserId;
    private String headFullName;
    private long teamsCount;
    private long membersCount;
    private Instant createdAt;
    private Instant updatedAt;
}