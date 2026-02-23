CREATE TABLE IF NOT EXISTS article (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(200) NOT NULL,
    slug VARCHAR(255) NULL,
    cover_image_url VARCHAR(1024) NULL,
    summary VARCHAR(500) NULL,
    content LONGTEXT NOT NULL,
    status VARCHAR(20) NOT NULL,
    author_id BIGINT NOT NULL,
    category_id BIGINT NULL,
    publish_time DATETIME NULL,
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_article_status (status),
    INDEX idx_article_publish_time (publish_time),
    INDEX idx_article_category_id (category_id),
    UNIQUE KEY uk_article_slug (slug)
);

CREATE TABLE IF NOT EXISTS category (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NULL,
    sort INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    UNIQUE KEY uk_category_name (name),
    INDEX idx_category_sort (sort)
);

CREATE TABLE IF NOT EXISTS tag (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(64) NOT NULL,
    description VARCHAR(255) NULL,
    sort INT NOT NULL DEFAULT 0,
    status VARCHAR(20) NOT NULL DEFAULT 'ENABLED',
    created_at DATETIME NOT NULL,
    updated_at DATETIME NOT NULL,
    UNIQUE KEY uk_tag_name (name),
    INDEX idx_tag_sort (sort)
);

CREATE TABLE IF NOT EXISTS article_tag (
    article_id BIGINT NOT NULL,
    tag_id BIGINT NOT NULL,
    PRIMARY KEY (article_id, tag_id),
    INDEX idx_article_tag_tag_id (tag_id)
);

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

CREATE TABLE IF NOT EXISTS site_setting (
    setting_key VARCHAR(64) PRIMARY KEY,
    setting_value VARCHAR(2048) NOT NULL,
    updated_by BIGINT NULL,
    updated_at DATETIME NOT NULL,
    INDEX idx_site_setting_updated_at (updated_at)
);
