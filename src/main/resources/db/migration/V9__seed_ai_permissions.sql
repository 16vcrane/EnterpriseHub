INSERT INTO sys_permission (
    permission_code, permission_name, resource_type, http_method, path_pattern, description,
    created_at, updated_at, deleted
) VALUES
    ('ai:ask', 'Ask knowledge assistant', 'API', 'POST', '/api/v1/ai/knowledge/ask',
        'Read-only knowledge assistant', NOW(3), NOW(3), 0),
    ('ai:assist', 'Use approval assistant', 'API', 'POST', '/api/v1/ai/applications/**/assist',
        'Read-only approval assistance', NOW(3), NOW(3), 0),
    ('ai:analytics', 'Query AI analytics', 'API', 'POST', '/api/v1/ai/analytics/query',
        'Whitelist-only natural-language analytics', NOW(3), NOW(3), 0)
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
JOIN sys_permission p ON p.permission_code IN ('ai:ask', 'ai:assist', 'ai:analytics')
WHERE r.role_code = 'ADMIN'
ON DUPLICATE KEY UPDATE created_at = sys_role_permission.created_at;
