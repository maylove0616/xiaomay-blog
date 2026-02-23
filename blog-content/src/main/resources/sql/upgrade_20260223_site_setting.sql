CREATE TABLE IF NOT EXISTS site_setting (
    setting_key VARCHAR(64) PRIMARY KEY,
    setting_value VARCHAR(2048) NOT NULL,
    updated_by BIGINT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_site_setting_updated_at (updated_at)
);

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('blogName', 'XIAOMAY BLOG', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('blogSubtitle', '内容与社区并行的个人博客', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('notice', '欢迎来到小May博客', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('openRegister', 'true', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('allowComment', 'true', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('homePageSize', '12', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;

INSERT INTO site_setting(setting_key, setting_value, updated_by, updated_at)
VALUES ('showFooterCard', 'true', NULL, NOW())
ON DUPLICATE KEY UPDATE
    setting_value = setting_value,
    updated_at = updated_at;
