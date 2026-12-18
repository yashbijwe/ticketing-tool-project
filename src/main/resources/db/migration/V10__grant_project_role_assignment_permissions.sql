INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('PROJECT_MANAGE_MEMBERS', 'PROJECT_ASSIGN_ROLES')
WHERE r.organization_id IS NULL
  AND r.scope = 'PROJECT'
  AND r.role_code IN ('PROJECT_ADMIN', 'PROJECT_MANAGER')
ON CONFLICT (role_id, permission_id) DO NOTHING;
