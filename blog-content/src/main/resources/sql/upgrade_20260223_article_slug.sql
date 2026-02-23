ALTER TABLE article
    ADD COLUMN slug VARCHAR(255) NULL AFTER title;

ALTER TABLE article
    ADD UNIQUE KEY uk_article_slug (slug);


