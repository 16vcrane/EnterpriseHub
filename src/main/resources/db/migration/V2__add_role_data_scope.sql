ALTER TABLE sys_role
    ADD COLUMN data_scope VARCHAR(16) NOT NULL DEFAULT 'SELF' AFTER description,
    ADD KEY idx_role_status_scope (status, data_scope);
