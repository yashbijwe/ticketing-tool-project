INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN (
    'PROJECT_VIEW',
    'PROJECT_EDIT_SETTINGS',
    'PROJECT_MANAGE_MEMBERS',
    'PROJECT_ASSIGN_ROLES',
    'TICKET_VIEW',
    'TICKET_CREATE',
    'TICKET_EDIT',
    'TICKET_DELETE',
    'TICKET_ASSIGN',
    'TICKET_CHANGE_STATUS'
)
WHERE r.scope = 'PROJECT'
  AND r.role_code = 'PROJECT_MANAGER'
ON CONFLICT (role_id, permission_id) DO NOTHING;
