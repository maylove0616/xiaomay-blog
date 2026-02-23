CREATE TABLE IF NOT EXISTS blog_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL,
    password_hash VARCHAR(100) NOT NULL,
    nickname VARCHAR(64) NULL,
    email VARCHAR(128) NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'USER',
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    UNIQUE KEY uk_blog_user_username (username),
    UNIQUE KEY uk_blog_user_email (email)
);

CREATE TABLE IF NOT EXISTS sys_role (
    code VARCHAR(32) PRIMARY KEY,
    name VARCHAR(64) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_permission (
    code VARCHAR(64) PRIMARY KEY,
    name VARCHAR(128) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS sys_role_permission (
    role_code VARCHAR(32) NOT NULL,
    permission_code VARCHAR(64) NOT NULL,
    created_at DATETIME NOT NULL,
    PRIMARY KEY (role_code, permission_code),
    INDEX idx_role_permission_permission_code (permission_code)
);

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

INSERT IGNORE INTO sys_role (code, name, status, created_at, updated_at) VALUES
('ADMIN', '系统管理员', 'ENABLED', NOW(), NOW()),
('EDITOR', '内容编辑', 'ENABLED', NOW(), NOW()),
('USER', '普通用户', 'ENABLED', NOW(), NOW());

INSERT IGNORE INTO sys_permission (code, name, status, created_at, updated_at) VALUES
('perm:article:write', '文章写操作', 'ENABLED', NOW(), NOW()),
('perm:category:write', '分类写操作', 'ENABLED', NOW(), NOW()),
('perm:tag:write', '标签写操作', 'ENABLED', NOW(), NOW()),
('perm:file:manage', '文件管理', 'ENABLED', NOW(), NOW()),
('perm:comment:moderate', '评论审核管理', 'ENABLED', NOW(), NOW()),
('perm:user:manage', '用户与角色管理', 'ENABLED', NOW(), NOW()),
('perm:audit:view', '审计日志查看', 'ENABLED', NOW(), NOW()),
('perm:settings:manage', '系统设置管理', 'ENABLED', NOW(), NOW());

INSERT IGNORE INTO sys_role_permission (role_code, permission_code, created_at) VALUES
('ADMIN', 'perm:article:write', NOW()),
('ADMIN', 'perm:category:write', NOW()),
('ADMIN', 'perm:tag:write', NOW()),
('ADMIN', 'perm:file:manage', NOW()),
('ADMIN', 'perm:comment:moderate', NOW()),
('ADMIN', 'perm:user:manage', NOW()),
('ADMIN', 'perm:audit:view', NOW()),
('ADMIN', 'perm:settings:manage', NOW()),
('EDITOR', 'perm:article:write', NOW()),
('EDITOR', 'perm:category:write', NOW()),
('EDITOR', 'perm:tag:write', NOW()),
('EDITOR', 'perm:file:manage', NOW()),
('EDITOR', 'perm:comment:moderate', NOW()),
('EDITOR', 'perm:audit:view', NOW());
