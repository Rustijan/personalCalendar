-- News is shared by all users; nothing here belongs to one profile.
CREATE TABLE news_article (
    id           BIGINT        GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Code from news-sources.yml, e.g. 'lenta'.
    source       VARCHAR(32)   NOT NULL,
    -- The article's identifier inside its source (RSS guid).
    external_id  VARCHAR(1000) NOT NULL,
    topic_code   VARCHAR(32)   NOT NULL REFERENCES topic (code),
    -- The source's own category, e.g. 'Силовые структуры'. Several map to one topic.
    category     VARCHAR(100)  NOT NULL,
    title        VARCHAR(300)  NOT NULL,
    description  VARCHAR(300)  NOT NULL,
    url          VARCHAR(1000) NOT NULL CHECK (url ~ '^https?://'),
    published_at TIMESTAMPTZ   NOT NULL,
    fetched_at   TIMESTAMPTZ   NOT NULL,
    -- The same article loaded again updates its row instead of adding another.
    UNIQUE (source, external_id)
);

CREATE INDEX news_article_published_idx ON news_article (published_at DESC);

-- Result of the latest loading of each source, so a failure can be shown.
CREATE TABLE news_source_status (
    source          VARCHAR(32)  PRIMARY KEY,
    last_success_at TIMESTAMPTZ,
    last_error_at   TIMESTAMPTZ,
    -- Message for the user; NULL when the latest attempt succeeded.
    last_error      VARCHAR(300)
);
