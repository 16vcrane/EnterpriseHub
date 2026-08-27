CREATE TABLE export_task (
    id BIGINT UNSIGNED PRIMARY KEY AUTO_INCREMENT,
    task_no VARCHAR(64) NOT NULL,
    requester_id BIGINT UNSIGNED NOT NULL,
    export_type VARCHAR(32) NOT NULL,
    status VARCHAR(16) NOT NULL DEFAULT 'NEW',
    filter_json JSON NULL,
    file_name VARCHAR(255) NULL,
    object_key VARCHAR(500) NULL,
    error_message VARCHAR(1000) NULL,
    completed_at DATETIME(3) NULL,
    created_at DATETIME(3) NOT NULL,
    updated_at DATETIME(3) NOT NULL,
    deleted TINYINT NOT NULL DEFAULT 0,
    version INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_export_task_no (task_no),
    KEY idx_export_requester_created (requester_id, created_at),
    KEY idx_export_status_created (status, created_at)
);
