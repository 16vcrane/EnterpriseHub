INSERT INTO sys_permission (
    permission_code, permission_name, resource_type, http_method, path_pattern, description,
    created_at, updated_at, deleted
) VALUES
    ('contract:read', 'Read contracts', 'API', 'GET', '/api/v1/contracts/**', 'View contracts', NOW(3), NOW(3), 0),
    ('contract:create', 'Create contracts', 'API', 'POST', '/api/v1/contracts', 'Create contracts', NOW(3), NOW(3), 0),
    ('contract:update', 'Update contracts', 'API', 'PUT', '/api/v1/contracts/**', 'Update contracts', NOW(3), NOW(3), 0),
    ('asset:read', 'Read assets', 'API', 'GET', '/api/v1/assets/**', 'View assets', NOW(3), NOW(3), 0),
    ('asset:create', 'Create assets', 'API', 'POST', '/api/v1/assets', 'Create assets', NOW(3), NOW(3), 0),
    ('asset:assign', 'Assign assets', 'API', 'POST', '/api/v1/assets/**/assign', 'Assign and return assets', NOW(3), NOW(3), 0),
    ('asset:transfer', 'Transfer assets', 'API', 'POST', '/api/v1/assets/**/transfer', 'Transfer assets', NOW(3), NOW(3), 0),
    ('asset:scrap', 'Scrap assets', 'API', 'POST', '/api/v1/assets/**/scrap', 'Scrap assets', NOW(3), NOW(3), 0),
    ('expense:read', 'Read expenses', 'API', 'GET', '/api/v1/expenses/**', 'View expenses', NOW(3), NOW(3), 0),
    ('expense:create', 'Create expenses', 'API', 'POST', '/api/v1/expenses', 'Create expenses', NOW(3), NOW(3), 0),
    ('expense:update', 'Update expenses', 'API', 'PUT', '/api/v1/expenses/**', 'Update expenses', NOW(3), NOW(3), 0),
    ('expense:finance', 'Process expenses', 'API', 'POST', '/api/v1/expenses/**/finance-process', 'Reimburse approved expenses', NOW(3), NOW(3), 0)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    resource_type = VALUES(resource_type),
    http_method = VALUES(http_method),
    path_pattern = VALUES(path_pattern),
    description = VALUES(description),
    updated_at = VALUES(updated_at);
