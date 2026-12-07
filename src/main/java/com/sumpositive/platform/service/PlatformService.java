package com.sumpositive.platform.service;

import com.sumpositive.platform.dto.request.OnboardOrganizationRequest;
import com.sumpositive.platform.dto.request.UpdatePlatformDefaultsRequest;
import com.sumpositive.platform.dto.response.PlatformAuditSummaryResponse;
import com.sumpositive.platform.dto.response.PlatformTemplateResponse;

import java.util.List;
import java.util.UUID;

public interface PlatformService {

    UUID onboardOrganization(OnboardOrganizationRequest request);

    List<PlatformTemplateResponse> getAllProjectTemplates();

    PlatformTemplateResponse getProjectTemplateByCode(String templateCode);

    void updatePlatformDefaults(UpdatePlatformDefaultsRequest request);

    PlatformAuditSummaryResponse getPlatformAuditSummary();
}