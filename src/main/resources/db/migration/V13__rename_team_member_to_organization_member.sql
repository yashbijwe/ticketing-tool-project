DO $$
DECLARE
    legacy_role RECORD;
    replacement_role_id UUID;
BEGIN
    FOR legacy_role IN
        SELECT id, organization_id
        FROM roles
        WHERE scope = 'ORGANIZATION'
          AND role_code = 'TEAM_MEMBER'
    LOOP
        SELECT id
        INTO replacement_role_id
        FROM roles
        WHERE scope = 'ORGANIZATION'
          AND role_code = 'ORGANIZATION_MEMBER'
          AND organization_id IS NOT DISTINCT FROM legacy_role.organization_id
          AND id <> legacy_role.id
        LIMIT 1;

        IF replacement_role_id IS NULL THEN
            UPDATE roles
            SET role_code = 'ORGANIZATION_MEMBER',
                display_name = 'Organization Member',
                updated_at = NOW()
            WHERE id = legacy_role.id;
        ELSE
            INSERT INTO role_permissions (role_id, permission_id)
            SELECT replacement_role_id, permission_id
            FROM role_permissions
            WHERE role_id = legacy_role.id
            ON CONFLICT (role_id, permission_id) DO NOTHING;

            DELETE FROM user_org_roles old_assignment
            USING user_org_roles replacement_assignment
            WHERE old_assignment.role_id = legacy_role.id
              AND replacement_assignment.role_id = replacement_role_id
              AND replacement_assignment.organization_id = old_assignment.organization_id
              AND replacement_assignment.user_id = old_assignment.user_id;

            UPDATE user_org_roles
            SET role_id = replacement_role_id,
                updated_at = NOW()
            WHERE role_id = legacy_role.id;

            DELETE FROM roles WHERE id = legacy_role.id;
        END IF;

        replacement_role_id := NULL;
    END LOOP;
END $$;
