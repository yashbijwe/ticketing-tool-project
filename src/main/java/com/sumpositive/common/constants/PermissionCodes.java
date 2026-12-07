package com.sumpositive.common.constants;

public final class PermissionCodes {

    private PermissionCodes() {
        throw new UnsupportedOperationException("Utility class cannot be instantiated");
    }

    // Platform Scope
    public static final String PLATFORM_MANAGE_DEFAULTS = "PLATFORM_MANAGE_DEFAULTS";
    public static final String PLATFORM_MANAGE_TEMPLATES = "PLATFORM_MANAGE_TEMPLATES";
    public static final String PLATFORM_ONBOARD_ORG = "PLATFORM_ONBOARD_ORG";
    public static final String PLATFORM_VIEW_AUDIT = "PLATFORM_VIEW_AUDIT";

    // Organization Scope
    public static final String ORG_EDIT_SETTINGS = "ORG_EDIT_SETTINGS";
    public static final String ORG_MANAGE_USERS = "ORG_MANAGE_USERS";
    public static final String ORG_MANAGE_TEAMS = "ORG_MANAGE_TEAMS";
    public static final String ORG_MANAGE_ROLES = "ORG_MANAGE_ROLES";
    public static final String ORG_VIEW_AUDIT_LOG = "ORG_VIEW_AUDIT_LOG";
    public static final String ORG_CREATE_PROJECT = "ORG_CREATE_PROJECT";

    // Project Scope
    public static final String PROJECT_VIEW = "PROJECT_VIEW";
    public static final String PROJECT_EDIT_SETTINGS = "PROJECT_EDIT_SETTINGS";
    public static final String PROJECT_MANAGE_MEMBERS = "PROJECT_MANAGE_MEMBERS";
    public static final String PROJECT_ASSIGN_ROLES = "PROJECT_ASSIGN_ROLES";
    public static final String PROJECT_MANAGE_SPRINTS = "PROJECT_MANAGE_SPRINTS";
    public static final String PROJECT_MANAGE_RELEASES = "PROJECT_MANAGE_RELEASES";
    public static final String PROJECT_VIEW_REPORTS = "PROJECT_VIEW_REPORTS";

    // Ticket / Work Item Scope
    public static final String TICKET_VIEW = "TICKET_VIEW";
    public static final String TICKET_CREATE = "TICKET_CREATE";
    public static final String TICKET_EDIT = "TICKET_EDIT";
    public static final String TICKET_ASSIGN = "TICKET_ASSIGN";
    public static final String TICKET_CHANGE_STATUS = "TICKET_CHANGE_STATUS";
    public static final String TICKET_DELETE = "TICKET_DELETE";
    public static final String TICKET_REVIEW = "TICKET_REVIEW";
    public static final String TICKET_QA_VERIFY = "TICKET_QA_VERIFY";

    // IT Support Scope
    public static final String SUPPORT_SUBMIT_REQUEST = "SUPPORT_SUBMIT_REQUEST";
    public static final String SUPPORT_WORK_QUEUE = "SUPPORT_WORK_QUEUE";
    public static final String SUPPORT_ASSIGN_AGENT = "SUPPORT_ASSIGN_AGENT";
    public static final String SUPPORT_ESCALATE = "SUPPORT_ESCALATE";
    public static final String SUPPORT_ADD_INTERNAL_NOTE = "SUPPORT_ADD_INTERNAL_NOTE";
    public static final String SUPPORT_RESOLVE_CLOSE = "SUPPORT_RESOLVE_CLOSE";
}