CREATE TABLE users (
    id            BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    full_name     VARCHAR(100) NOT NULL,
    email         VARCHAR(255) NOT NULL UNIQUE CHECK (email = lower(email)),
    password_hash VARCHAR(255) NOT NULL,
    demo          BOOLEAN      NOT NULL,
    created_at    TIMESTAMPTZ  NOT NULL
);

CREATE TABLE campuses (
    id   BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    demo BOOLEAN      NOT NULL DEFAULT false
);
CREATE UNIQUE INDEX campuses_name ON campuses (lower(name));

-- A user without a row here has the default settings.
CREATE TABLE settings (
    user_id       BIGINT  PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    day_start     TIME    NOT NULL,
    weekday_hours INT     NOT NULL CHECK (weekday_hours BETWEEN 0 AND 10),
    weekend_hours INT     NOT NULL CHECK (weekend_hours BETWEEN 0 AND 10),
    rest_day      INT     CHECK (rest_day BETWEEN 1 AND 7), -- 1 is Monday
    campus_id     BIGINT  REFERENCES campuses(id),
    shares        BOOLEAN NOT NULL -- agreed to count in the campus averages
);

CREATE TABLE tasks (
    id      BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    title   VARCHAR(120) NOT NULL,
    course  VARCHAR(60)  NOT NULL,
    due     DATE         NOT NULL,
    hours   INT          NOT NULL CHECK (hours BETWEEN 1 AND 100)
);
CREATE INDEX tasks_user ON tasks (user_id, due);

-- Hours worked on a task, by day. The sum shows how much is left.
CREATE TABLE work (
    task_id BIGINT NOT NULL REFERENCES tasks(id) ON DELETE CASCADE,
    day     DATE   NOT NULL,
    hours   INT    NOT NULL CHECK (hours > 0),
    PRIMARY KEY (task_id, day)
);

CREATE TABLE checkins (
    user_id  BIGINT       NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    day      DATE         NOT NULL,
    stress   INT          NOT NULL CHECK (stress BETWEEN 1 AND 5),
    energy   INT          NOT NULL CHECK (energy BETWEEN 1 AND 5),
    sleep    NUMERIC(3,1) NOT NULL CHECK (sleep BETWEEN 0 AND 16),
    study    NUMERIC(3,1) NOT NULL CHECK (study BETWEEN 0 AND 16),
    breaks   INT          NOT NULL CHECK (breaks BETWEEN 0 AND 20),
    -- Open hours of work due within 7 days, saved on that day. Later it could not be worked out any more.
    due_soon INT          NOT NULL CHECK (due_soon >= 0),
    PRIMARY KEY (user_id, day)
);

-- Averages of finished weeks. A row is written once and never changed. Too few students: the values stay empty.
CREATE TABLE campus_weeks (
    campus_id BIGINT NOT NULL REFERENCES campuses(id) ON DELETE CASCADE,
    week      DATE   NOT NULL, -- its Monday
    students  INT,             -- rounded down to tens
    stress    NUMERIC(3,1),
    energy    NUMERIC(3,1),
    sleep     NUMERIC(3,1),
    study     NUMERIC(3,1),
    PRIMARY KEY (campus_id, week)
);
