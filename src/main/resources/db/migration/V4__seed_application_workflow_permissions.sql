INSERT INTO sys_permission (
    permission_code, permission_name, resource_type, http_method, path_pattern, description,
    created_at, updated_at, deleted
) VALUES
    ('application:read', 'Read applications', 'API', 'GET', '/api/v1/applications/**', 'View applications', NOW(3), NOW(3), 0),
    ('application:create', 'Create applications', 'API', 'POST', '/api/v1/applications', 'Create application drafts', NOW(3), NOW(3), 0),
    ('application:update', 'Update applications', 'API', 'PUT', '/api/v1/applications/**', 'Update application drafts', NOW(3), NOW(3), 0),
    ('application:delete', 'Delete applications', 'API', 'DELETE', '/api/v1/applications/**', 'Delete application drafts', NOW(3), NOW(3), 0),
    ('application:submit', 'Submit applications', 'API', 'POST', '/api/v1/applications/**/submit', 'Submit applications', NOW(3), NOW(3), 0),
    ('application:cancel', 'Cancel applications', 'API', 'POST', '/api/v1/applications/**/cancel', 'Cancel applications', NOW(3), NOW(3), 0),
    ('approval:read', 'Read approvals', 'API', 'GET', '/api/v1/approvals/**', 'View approval work items', NOW(3), NOW(3), 0),
    ('approval:claim', 'Claim approvals', 'API', 'POST', '/api/v1/approvals/**/claim', 'Claim role approval tasks', NOW(3), NOW(3), 0),
    ('application:approve', 'Approve applications', 'API', 'POST', '/api/v1/approvals/**/approve', 'Approve application tasks', NOW(3), NOW(3), 0),
    ('application:reject', 'Reject applications', 'API', 'POST', '/api/v1/approvals/**/reject', 'Reject application tasks', NOW(3), NOW(3), 0),
    ('workflow:read', 'Read workflow definitions', 'API', 'GET', '/api/v1/workflow/definitions', 'View workflow definitions', NOW(3), NOW(3), 0),
    ('workflow:create', 'Create workflow definitions', 'API', 'POST', '/api/v1/workflow/definitions', 'Create workflow definitions', NOW(3), NOW(3), 0),
    ('workflow:publish', 'Publish workflow definitions', 'API', 'POST', '/api/v1/workflow/definitions/**/publish', 'Publish workflow definitions', NOW(3), NOW(3), 0)
ON DUPLICATE KEY UPDATE
    permission_name = VALUES(permission_name),
    resource_type = VALUES(resource_type),
    http_method = VALUES(http_method),
    path_pattern = VALUES(path_pattern),
    description = VALUES(description),
    updated_at = VALUES(updated_at);
