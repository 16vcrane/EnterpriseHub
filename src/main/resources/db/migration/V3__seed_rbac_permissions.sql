INSERT INTO sys_permission (
    permission_code, permission_name, resource_type, http_method, path_pattern, description,
    created_at, updated_at, deleted
) VALUES
    ('user:read', 'Read users', 'API', 'GET', '/api/v1/users/**', 'View users', NOW(3), NOW(3), 0),
    ('user:create', 'Create users', 'API', 'POST', '/api/v1/users', 'Create users', NOW(3), NOW(3), 0),
    ('user:update', 'Update users', 'API', 'PUT', '/api/v1/users/**', 'Update users', NOW(3), NOW(3), 0),
    ('user:delete', 'Delete users', 'API', 'DELETE', '/api/v1/users/**', 'Delete users', NOW(3), NOW(3), 0),
    ('department:read', 'Read departments', 'API', 'GET', '/api/v1/departments/tree', 'View department tree', NOW(3), NOW(3), 0),
    ('department:create', 'Create departments', 'API', 'POST', '/api/v1/departments', 'Create departments', NOW(3), NOW(3), 0),
    ('department:update', 'Update departments', 'API', 'PUT', '/api/v1/departments/**', 'Update departments', NOW(3), NOW(3), 0),
    ('department:delete', 'Delete departments', 'API', 'DELETE', '/api/v1/departments/**', 'Delete departments', NOW(3), NOW(3), 0),
    ('role:read', 'Read roles', 'API', 'GET', '/api/v1/roles', 'View roles', NOW(3), NOW(3), 0),
    ('role:create', 'Create roles', 'API', 'POST', '/api/v1/roles', 'Create roles', NOW(3), NOW(3), 0),
    ('role:update', 'Update roles', 'API', 'PUT', '/api/v1/roles/**', 'Update roles', NOW(3), NOW(3), 0),
    ('permission:read', 'Read permissions', 'API', 'GET', '/api/v1/permissions', 'View permissions', NOW(3), NOW(3), 0)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    resource_type = VALUES(resource_type),
    http_method = VALUES(http_method),
    path_pattern = VALUES(path_pattern),
    description = VALUES(description),
    updated_at = VALUES(updated_at);
