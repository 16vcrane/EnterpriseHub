INSERT INTO sys_department (
    parent_id, dept_code, dept_name, leader_id, sort_no, status,
    created_at, updated_at, deleted, version
)
SELECT NULL, 'ROOT', 'EnterpriseHub', NULL, 0, 'ENABLED', NOW(3), NOW(3), 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM sys_department WHERE dept_code = 'ROOT'
);

INSERT INTO sys_role (
    role_code, role_name, description, data_scope, status,
    created_at, updated_at, deleted, version
)
SELECT 'ADMIN', 'Administrator', 'Development bootstrap administrator', 'ALL', 'ENABLED',
       NOW(3), NOW(3), 0, 0
WHERE NOT EXISTS (
    SELECT 1 FROM sys_role WHERE role_code = 'ADMIN'
);

INSERT INTO sys_user (
    username, password_hash, real_name, department_id, status,
    created_at, updated_at, deleted, version
)
SELECT 'admin', '$2y$10$Ea13xuiOPbspO2f7X7tn8uGBofbTAMtTQ89oJRgTkUasEOYkS8jHe',
       'Development Administrator', d.id, 'ENABLED', NOW(3), NOW(3), 0, 0
FROM sys_department d
WHERE d.dept_code = 'ROOT'
  AND NOT EXISTS (SELECT 1 FROM sys_user WHERE username = 'admin');

INSERT INTO sys_user_role (user_id, role_id, created_at)
SELECT u.id, r.id, NOW(3)
FROM sys_user u
JOIN sys_role r ON r.role_code = 'ADMIN'
WHERE u.username = 'admin'
ON DUPLICATE KEY UPDATE created_at = sys_user_role.created_at;

INSERT INTO sys_role_permission (role_id, permission_id, created_at)
SELECT r.id, p.id, NOW(3)
FROM sys_role r
CROSS JOIN sys_permission p
WHERE r.role_code = 'ADMIN'
ON DUPLICATE KEY UPDATE created_at = sys_role_permission.created_at;
