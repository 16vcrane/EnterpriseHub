CREATE TABLE sys_department (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    parent_id BIGINT UNSIGNED NULL,
    dept_code VARCHAR(64) NOT NULL,
    dept_name VARCHAR(100) NOT NULL,
    leader_id BIGINT UNSIGNED NULL,
    sort_no INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dept_code (dept_code),
    KEY idx_dept_parent (parent_id),
    KEY idx_dept_status (status)
);

CREATE TABLE sys_user (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    real_name VARCHAR(100) NOT NULL,
    phone VARCHAR(32) NULL,
    email VARCHAR(128) NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    last_login_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_user_username (username),
    UNIQUE KEY uk_user_phone (phone),
    KEY idx_user_department (department_id),
    KEY idx_user_status (status)
);

CREATE TABLE sys_role (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    description VARCHAR(255) NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_role_code (role_code)
);

CREATE TABLE sys_permission (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    permission_code VARCHAR(100) NOT NULL,
    permission_name VARCHAR(100) NOT NULL,
    resource_type VARCHAR(32) NOT NULL,
    http_method VARCHAR(16) NULL,
    path_pattern VARCHAR(255) NULL,
    description VARCHAR(255) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_permission_code (permission_code)
);

CREATE TABLE sys_user_role (
    user_id BIGINT UNSIGNED NOT NULL,
    role_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

CREATE TABLE sys_role_permission (
    role_id BIGINT UNSIGNED NOT NULL,
    permission_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    PRIMARY KEY (role_id, permission_id)
);

CREATE TABLE sys_dictionary (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    dict_type VARCHAR(64) NOT NULL,
    dict_code VARCHAR(64) NOT NULL,
    dict_label VARCHAR(100) NOT NULL,
    dict_value VARCHAR(255) NOT NULL,
    sort_no INT NOT NULL DEFAULT 0,
    status VARCHAR(16) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_dict_type_code (dict_type, dict_code),
    KEY idx_dict_type_status (dict_type, status)
);

CREATE TABLE business_application (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_no VARCHAR(64) NOT NULL,
    type VARCHAR(32) NOT NULL,
    title VARCHAR(200) NOT NULL,
    applicant_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    amount DECIMAL(18,2) NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    current_node_code VARCHAR(64) NULL,
    business_data JSON NULL,
    submitted_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_application_no (application_no),
    KEY idx_application_applicant (applicant_id, created_at),
    KEY idx_application_department (department_id, created_at),
    KEY idx_application_status (status, created_at),
    KEY idx_application_type (type, created_at)
);

CREATE TABLE file_object (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    file_key VARCHAR(255) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(128) NOT NULL,
    file_size BIGINT UNSIGNED NOT NULL,
    bucket VARCHAR(100) NOT NULL,
    object_key VARCHAR(500) NOT NULL,
    sha256 CHAR(64) NULL,
    uploader_id BIGINT UNSIGNED NOT NULL,
    created_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_file_key (file_key),
    KEY idx_file_uploader (uploader_id)
);

CREATE TABLE application_attachment (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    file_id BIGINT UNSIGNED NOT NULL,
    attachment_type VARCHAR(32) NOT NULL DEFAULT 'GENERAL',
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_application_file (application_id, file_id),
    KEY idx_attachment_application (application_id)
);

CREATE TABLE workflow_definition (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    definition_code VARCHAR(64) NOT NULL,
    definition_name VARCHAR(100) NOT NULL,
    business_type VARCHAR(32) NOT NULL,
    version_no INT NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'DRAFT',
    description VARCHAR(255) NULL,
    created_by BIGINT UNSIGNED NOT NULL,
    published_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_workflow_definition_version (definition_code, version_no),
    KEY idx_workflow_business_status (business_type, status)
);

CREATE TABLE workflow_node (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    definition_id BIGINT UNSIGNED NOT NULL,
    node_code VARCHAR(64) NOT NULL,
    node_name VARCHAR(100) NOT NULL,
    node_type VARCHAR(16) NOT NULL DEFAULT 'APPROVAL',
    sequence_no INT NOT NULL,
    assignee_type VARCHAR(32) NOT NULL,
    assignee_value VARCHAR(255) NOT NULL,
    condition_expression VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_workflow_node (definition_id, node_code),
    UNIQUE KEY uk_workflow_sequence (definition_id, sequence_no),
    KEY idx_workflow_node_definition (definition_id)
);

CREATE TABLE workflow_instance (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    instance_no VARCHAR(64) NOT NULL,
    definition_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PROCESSING',
    current_node_code VARCHAR(64) NULL,
    started_at DATETIME(3) NOT NULL,
    finished_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_workflow_instance_no (instance_no),
    UNIQUE KEY uk_workflow_application (application_id),
    KEY idx_workflow_instance_status (status, updated_at)
);

CREATE TABLE approval_task (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL,
    instance_id BIGINT UNSIGNED NOT NULL,
    node_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    assignee_id BIGINT UNSIGNED NULL,
    assignee_role_code VARCHAR(64) NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    claimed_at DATETIME(3) NULL,
    completed_at DATETIME(3) NULL,
    due_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_approval_task_no (task_no),
    KEY idx_task_assignee_status (assignee_id, status, created_at),
    KEY idx_task_application (application_id),
    KEY idx_task_instance_node (instance_id, node_id)
);

CREATE TABLE approval_record (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT UNSIGNED NOT NULL,
    instance_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NOT NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    action VARCHAR(32) NOT NULL,
    comment VARCHAR(1000) NULL,
    before_status VARCHAR(32) NOT NULL,
    after_status VARCHAR(32) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_approval_record_application (application_id, created_at),
    KEY idx_approval_record_operator (operator_id, created_at)
);

CREATE TABLE contract (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    contract_no VARCHAR(64) NOT NULL,
    name VARCHAR(200) NOT NULL,
    contract_type VARCHAR(32) NOT NULL,
    party_a VARCHAR(200) NOT NULL,
    party_b VARCHAR(200) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    start_date DATE NOT NULL,
    end_date DATE NOT NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    owner_id BIGINT UNSIGNED NOT NULL,
    department_id BIGINT UNSIGNED NOT NULL,
    application_id BIGINT UNSIGNED NULL,
    content_summary VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_contract_no (contract_no),
    KEY idx_contract_end_date (end_date, status),
    KEY idx_contract_status (status, updated_at),
    KEY idx_contract_owner (owner_id),
    KEY idx_contract_application (application_id)
);

CREATE TABLE asset (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    asset_no VARCHAR(64) NOT NULL,
    asset_name VARCHAR(200) NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    serial_no VARCHAR(128) NULL,
    purchase_amount DECIMAL(18,2) NOT NULL,
    purchase_date DATE NULL,
    location VARCHAR(255) NULL,
    status VARCHAR(32) NOT NULL DEFAULT 'AVAILABLE',
    custodian_id BIGINT UNSIGNED NULL,
    department_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_asset_no (asset_no),
    UNIQUE KEY uk_asset_serial (serial_no),
    KEY idx_asset_status (status),
    KEY idx_asset_custodian (custodian_id),
    KEY idx_asset_department (department_id)
);

CREATE TABLE asset_request (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    asset_id BIGINT UNSIGNED NULL,
    request_type VARCHAR(32) NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    expected_return_date DATE NULL,
    reason VARCHAR(500) NOT NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_asset_request_application (application_id),
    KEY idx_asset_request_asset (asset_id)
);

CREATE TABLE asset_record (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    asset_id BIGINT UNSIGNED NOT NULL,
    operator_id BIGINT UNSIGNED NOT NULL,
    from_user_id BIGINT UNSIGNED NULL,
    to_user_id BIGINT UNSIGNED NULL,
    from_department_id BIGINT UNSIGNED NULL,
    to_department_id BIGINT UNSIGNED NULL,
    action VARCHAR(32) NOT NULL,
    remark VARCHAR(500) NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_asset_record_asset (asset_id, created_at),
    KEY idx_asset_record_operator (operator_id, created_at)
);

CREATE TABLE expense (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    application_id BIGINT UNSIGNED NOT NULL,
    expense_no VARCHAR(64) NOT NULL,
    expense_type VARCHAR(32) NOT NULL,
    total_amount DECIMAL(18,2) NOT NULL,
    currency CHAR(3) NOT NULL DEFAULT 'CNY',
    invoice_count INT NOT NULL DEFAULT 0,
    finance_status VARCHAR(32) NOT NULL DEFAULT 'PENDING',
    reimbursement_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_expense_no (expense_no),
    UNIQUE KEY uk_expense_application (application_id),
    KEY idx_expense_finance_status (finance_status, created_at)
);

CREATE TABLE expense_item (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    expense_id BIGINT UNSIGNED NOT NULL,
    expense_date DATE NOT NULL,
    category_code VARCHAR(64) NOT NULL,
    description VARCHAR(500) NOT NULL,
    amount DECIMAL(18,2) NOT NULL,
    invoice_file_id BIGINT UNSIGNED NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_expense_item_expense (expense_id),
    KEY idx_expense_item_date (expense_date)
);

CREATE TABLE notification (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    recipient_id BIGINT UNSIGNED NOT NULL,
    channel VARCHAR(16) NOT NULL DEFAULT 'IN_APP',
    title VARCHAR(200) NOT NULL,
    content VARCHAR(2000) NOT NULL,
    business_type VARCHAR(32) NULL,
    business_id BIGINT UNSIGNED NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'UNREAD',
    sent_at DATETIME(3) NULL,
    read_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_notification_recipient (recipient_id, status, created_at),
    KEY idx_notification_business (business_type, business_id)
);

CREATE TABLE audit_log (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    trace_id VARCHAR(64) NULL,
    user_id BIGINT UNSIGNED NULL,
    username VARCHAR(64) NULL,
    operation VARCHAR(100) NOT NULL,
    module VARCHAR(64) NOT NULL,
    resource_type VARCHAR(64) NULL,
    resource_id VARCHAR(64) NULL,
    request_method VARCHAR(16) NULL,
    request_uri VARCHAR(500) NULL,
    request_ip VARCHAR(64) NULL,
    result VARCHAR(16) NOT NULL,
    error_code VARCHAR(64) NULL,
    detail_json JSON NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_audit_user_created (user_id, created_at),
    KEY idx_audit_resource (resource_type, resource_id, created_at),
    KEY idx_audit_created_at (created_at)
);

CREATE TABLE outbox_event (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    event_id CHAR(36) NOT NULL,
    aggregate_type VARCHAR(64) NOT NULL,
    aggregate_id BIGINT UNSIGNED NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    payload_json JSON NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    retry_count INT NOT NULL DEFAULT 0,
    next_retry_at DATETIME(3) NULL,
    published_at DATETIME(3) NULL,
    last_error VARCHAR(1000) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_outbox_event_id (event_id),
    KEY idx_outbox_dispatch (status, next_retry_at, id),
    KEY idx_outbox_aggregate (aggregate_type, aggregate_id)
);

CREATE TABLE ai_query_log (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT UNSIGNED NOT NULL,
    query_type VARCHAR(32) NOT NULL,
    question VARCHAR(2000) NOT NULL,
    intent_code VARCHAR(64) NULL,
    safe_query_code VARCHAR(128) NULL,
    answer_text TEXT NULL,
    source_refs_json JSON NULL,
    risk_flags_json JSON NULL,
    model_name VARCHAR(100) NULL,
    latency_ms INT NULL,
    created_at DATETIME(3) NOT NULL,
    KEY idx_ai_query_user_created (user_id, created_at),
    KEY idx_ai_query_type_created (query_type, created_at)
);

CREATE TABLE auth_session (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    session_id CHAR(36) NOT NULL,
    user_id BIGINT UNSIGNED NOT NULL,
    refresh_token_hash CHAR(64) NOT NULL,
    device_info VARCHAR(255) NULL,
    ip VARCHAR(64) NULL,
    expires_at DATETIME(3) NOT NULL,
    revoked_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    UNIQUE KEY uk_auth_session (session_id),
    KEY idx_auth_session_user (user_id, revoked_at),
    KEY idx_auth_session_expire (expires_at)
);
