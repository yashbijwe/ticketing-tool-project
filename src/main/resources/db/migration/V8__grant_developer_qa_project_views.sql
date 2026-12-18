-- V7 created these built-in project roles without view permissions.
INSERT INTO role_permissions (role_id, permission_id)
SELECT r.id, p.id
FROM roles r
JOIN permissions p ON p.code IN ('PROJECT_VIEW', 'TICKET_VIEW')
WHERE r.organization_id IS NULL
  AND r.system_defined
  AND r.scope = 'PROJECT'
  AND r.role_code IN ('DEVELOPER', 'QA_ENGINEER')
ON CONFLICT (role_id, permission_id) DO NOTHING;
