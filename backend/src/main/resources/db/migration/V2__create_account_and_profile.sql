-- Login data. Kept apart from personal data (spec, section 7).
CREATE TABLE user_account (
    id            BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    -- Stored in lower case, so "Anna@Mail.ru" and "anna@mail.ru" are one account.
    email         VARCHAR(254) NOT NULL UNIQUE CHECK (email = lower(email)),
    -- bcrypt hash, e.g. "{bcrypt}$2a$10$..."; the password itself is never stored.
    password_hash VARCHAR(100) NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Personal data. One profile per account (user_id is UNIQUE).
CREATE TABLE profile (
    id          BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id     BIGINT       NOT NULL UNIQUE REFERENCES user_account (id) ON DELETE CASCADE,
    name        VARCHAR(50)  NOT NULL CHECK (length(trim(name)) > 0),
    birth_date  DATE         NOT NULL,
    -- IANA time zone from the browser, e.g. "Europe/Moscow". Decides what "today" is.
    time_zone   VARCHAR(64)  NOT NULL,
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    updated_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- Chosen interests: which topics a profile follows.
CREATE TABLE profile_interest (
    profile_id  BIGINT       NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    topic_code  VARCHAR(32)  NOT NULL REFERENCES topic (code),
    PRIMARY KEY (profile_id, topic_code)
);
