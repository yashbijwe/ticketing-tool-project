DELETE FROM role_permissions rp
USING roles r, permissions p
WHERE rp.role_id = r.id
  AND rp.permission_id = p.id
  AND r.organization_id IS NULL
  AND r.scope = 'ORGANIZATION'
  AND r.role_code = 'PROJECT_MANAGER'
  AND p.code = 'ORG_CREATE_PROJECT';

UPDATE roles
SET description = 'Coordinates delivery within assigned projects; project creation requires an explicit organization grant.'
WHERE organization_id IS NULL
  AND scope = 'ORGANIZATION'
  AND role_code = 'PROJECT_MANAGER';
