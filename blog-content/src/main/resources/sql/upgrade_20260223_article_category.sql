ALTER TABLE article
    ADD COLUMN category_id BIGINT NULL AFTER author_id;

ALTER TABLE article
    ADD INDEX idx_article_category_id (category_id);
