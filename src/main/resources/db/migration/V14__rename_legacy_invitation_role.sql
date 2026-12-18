UPDATE user_invitations
SET assigned_org_role = 'ORGANIZATION_MEMBER',
    updated_at = NOW()
WHERE assigned_org_role = 'TEAM_MEMBER';
