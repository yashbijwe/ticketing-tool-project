package com.sumpositive.organization.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TeamResponse {

    private UUID id;
    private String name;
    private String description;
    private UUID departmentId;
    private String departmentName;
    private UUID leadUserId;
    private String leadFullName;
    private int membersCount;
    private List<TeamMemberSummaryDto> members;
    private Instant createdAt;
    private Instant updatedAt;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TeamMemberSummaryDto {
        private UUID userId;
        private String fullName;
        private String email;
        private String roleLabel;
        private boolean teamLead;
    }
}