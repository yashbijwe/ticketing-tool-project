package com.sumpositive.common.enums;

public enum ProjectRoleType {
    PROJECT_ADMIN(true),
    PROJECT_MANAGER(true),
    SCRUM_MASTER(true),
    PRODUCT_OWNER(true),
    BUSINESS_ANALYST(true),
    TECHNICAL_LEAD(true),
    DEVELOPER(true),
    QA_ENGINEER(true),
    DEVOPS_ENGINEER(true),
    RELEASE_MANAGER(true),
    UI_UX_DESIGNER(true),
    TECHNICAL_REVIEWER(true),
    VIEWER(true),
    STAKEHOLDER(false); // Optional role; excluded from default Software Development template (BR-014)

    private final boolean defaultSoftwareDevRole;

    ProjectRoleType(boolean defaultSoftwareDevRole) {
        this.defaultSoftwareDevRole = defaultSoftwareDevRole;
    }

    public boolean isDefaultSoftwareDevRole() {
        return defaultSoftwareDevRole;
    }
} 