CREATE TABLE IF NOT EXISTS file_object (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    biz_type VARCHAR(32) NOT NULL,
    origin_name VARCHAR(255) NULL,
    object_key VARCHAR(512) NOT NULL,
    size BIGINT NOT NULL,
    content_type VARCHAR(128) NULL,
    url VARCHAR(1024) NOT NULL,
    uploader_id BIGINT NULL,
    created_at DATETIME NOT NULL,
    UNIQUE KEY uk_file_object_key (object_key),
    INDEX idx_file_object_created_at (created_at),
    INDEX idx_file_object_biz_type (biz_type)
);
