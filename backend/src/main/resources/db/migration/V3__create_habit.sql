-- A habit belongs to one profile. "Deleting" sets archived_on, so marks
-- from earlier days stay in the history.
CREATE TABLE habit (
    id          BIGINT       GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    profile_id  BIGINT       NOT NULL REFERENCES profile (id) ON DELETE CASCADE,
    title       VARCHAR(100) NOT NULL CHECK (length(trim(title)) > 0),
    -- First day the habit is shown.
    start_date  DATE         NOT NULL,
    -- First day the habit is no longer shown; NULL while it is active.
    archived_on DATE         CHECK (archived_on >= start_date),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

CREATE INDEX habit_profile_idx ON habit (profile_id);

-- A row means "done on this day"; no row means "not done".
-- The primary key makes a second mark for the same day impossible.
CREATE TABLE habit_completion (
    habit_id     BIGINT      NOT NULL REFERENCES habit (id) ON DELETE CASCADE,
    date         DATE        NOT NULL,
    completed_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (habit_id, date)
);
