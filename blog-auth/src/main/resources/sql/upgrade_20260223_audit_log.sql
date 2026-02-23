CREATE TABLE IF NOT EXISTS audit_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    operator_id BIGINT NULL,
    operator_username VARCHAR(64) NULL,
    operator_role VARCHAR(20) NULL,
    action VARCHAR(64) NOT NULL,
    target_type VARCHAR(32) NULL,
    target_id VARCHAR(64) NULL,
    detail VARCHAR(500) NULL,
    created_at DATETIME NOT NULL,
    INDEX idx_audit_log_created_at (created_at),
    INDEX idx_audit_log_action (action),
    INDEX idx_audit_log_operator_id (operator_id)
);

INSERT IGNORE INTO sys_permission (code, name, status, created_at, updated_at)
VALUES ('perm:audit:view', '审计日志查看', 'ENABLED', NOW(), NOW());

INSERT IGNORE INTO sys_role_permission (role_code, permission_code, created_at)
VALUES ('ADMIN', 'perm:audit:view', NOW()),
       ('EDITOR', 'perm:audit:view', NOW());
