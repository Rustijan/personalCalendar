-- "Interesting" / "not interesting" marks. The primary key allows one mark per
-- article, so repeated clicks cannot add up.
CREATE TABLE news_feedback (
    profile_id BIGINT      NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    -- No CASCADE here: the cleanup of old news must skip marked articles.
    article_id BIGINT      NOT NULL REFERENCES news_article (id),
    value      VARCHAR(7)  NOT NULL CHECK (value IN ('LIKE', 'DISLIKE')),
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (profile_id, article_id)
);

-- The cleanup looks marks up by article.
CREATE INDEX news_feedback_article_idx ON news_feedback (article_id);

-- What the program learned from the marks: points per topic.
CREATE TABLE topic_weight (
    profile_id BIGINT      NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    topic_code VARCHAR(32) NOT NULL REFERENCES topic (code),
    weight     SMALLINT    NOT NULL CHECK (weight BETWEEN -45 AND 30),
    updated_at TIMESTAMPTZ NOT NULL,
    PRIMARY KEY (profile_id, topic_code)
);
