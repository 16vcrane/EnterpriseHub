ALTER TABLE audit_log
    ADD COLUMN event_id CHAR(36) NULL AFTER trace_id,
    ADD UNIQUE KEY uk_audit_event_id (event_id);

INSERT INTO sys_permission (
    permission_code, permission_name, resource_type, http_method, path_pattern, description,
    created_at, updated_at, deleted
) VALUES
    ('audit:read', 'Read audit logs', 'API', 'GET', '/api/v1/audit-logs', 'View audit logs', NOW(3), NOW(3), 0),
    ('report:read', 'Read dashboard reports', 'API', 'GET', '/api/v1/dashboard/**', 'View dashboard reports', NOW(3), NOW(3), 0)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    resource_type = VALUES(resource_type),
    http_method = VALUES(http_method),
    path_pattern = VALUES(path_pattern),
    description = VALUES(description),
    updated_at = VALUES(updated_at);

INSERT INTO sys_role_permission (role_id, permission_id, created_at)
SELECT r.id, p.id, NOW(3)
FROM sys_role r
JOIN sys_permission p ON p.permission_code IN ('audit:read', 'report:read')
WHERE r.role_code = 'ADMIN'
ON DUPLICATE KEY UPDATE created_at = sys_role_permission.created_at;
