package com.sumpositive.platform.dto.response;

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
public class PlatformAuditSummaryResponse {

    private long totalOrganizations;
    private long activeOrganizations;
    private long totalPlatformUsers;
    private long activeTemplatesCount;
    private List<RecentOrgOnboardingItem> recentOnboardings;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class RecentOrgOnboardingItem {
        private UUID organizationId;
        private String organizationName;
        private String primaryDomain;
        private String onboardedBy;
        private Instant onboardedAt;
    }
}