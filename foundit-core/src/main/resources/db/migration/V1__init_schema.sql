-- Enums

CREATE TYPE user_role AS ENUM (
    'User',
    'Moderator'
);

CREATE TYPE report_kind AS ENUM (
    'Lost',
    'Found'
);

CREATE TYPE report_status AS ENUM (
    'Open',
    'Matched',
    'Closed'
);

CREATE TYPE match_status AS ENUM (
    'Pending',
    'Confirmed',
    'Rejected'
);

-- Users

CREATE TABLE users (
    id            uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    email         varchar(255) NOT NULL UNIQUE,
    password_hash varchar(100) NOT NULL,
    display_name  varchar(100) NOT NULL,
    role          user_role NOT NULL,
    created_at    timestamptz NOT NULL DEFAULT now()
);

-- Reports

CREATE TABLE reports (
    id          uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    author_id   uuid NOT NULL,
    kind        report_kind NOT NULL,
    title       varchar(50) NOT NULL,
    description text NOT NULL,
    category    varchar(50) NOT NULL,
    city        varchar(120) NOT NULL,
    location    varchar(255) NOT NULL,
    occurred_at timestamptz NOT NULL,
    status      report_status NOT NULL,
    created_at  timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT fk_reports_author
        FOREIGN KEY (author_id)
        REFERENCES users (id)
);

-- Keywords

CREATE TABLE keywords (
    id   uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    name varchar(20) NOT NULL UNIQUE
);

-- Report keywords

CREATE TABLE report_keywords (
    report_id  uuid NOT NULL,
    keyword_id uuid NOT NULL,

    PRIMARY KEY (report_id, keyword_id),

    CONSTRAINT fk_report_keywords_report
        FOREIGN KEY (report_id)
        REFERENCES reports (id),

    CONSTRAINT fk_report_keywords_keyword
        FOREIGN KEY (keyword_id)
        REFERENCES keywords (id)
);

-- Matches

CREATE TABLE matches (
    id              uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    lost_report_id  uuid NOT NULL,
    found_report_id uuid NOT NULL,
    score           integer NOT NULL CHECK (score >= 0),
    status          match_status NOT NULL,
    reviewed_by     uuid,
    reviewed_at     timestamptz,
    created_at      timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT fk_matches_lost_report
        FOREIGN KEY (lost_report_id)
        REFERENCES reports (id),

    CONSTRAINT fk_matches_found_report
        FOREIGN KEY (found_report_id)
        REFERENCES reports (id),

    CONSTRAINT fk_matches_reviewed_by
        FOREIGN KEY (reviewed_by)
        REFERENCES users (id),

    CONSTRAINT uq_matches_report_pair
        UNIQUE (lost_report_id, found_report_id),

    CONSTRAINT ck_matches_different_reports
        CHECK (lost_report_id <> found_report_id)
);

-- Notifications

CREATE TABLE notifications (
    id           uuid PRIMARY KEY DEFAULT gen_random_uuid(),
    recipient_id uuid NOT NULL,
    match_id     uuid NOT NULL,
    message      text NOT NULL,
    is_read      boolean NOT NULL DEFAULT false,
    created_at   timestamptz NOT NULL DEFAULT now(),

    CONSTRAINT fk_notifications_recipient
        FOREIGN KEY (recipient_id)
        REFERENCES users (id),

    CONSTRAINT fk_notifications_match
        FOREIGN KEY (match_id)
        REFERENCES matches (id)
);

-- Indexes

CREATE INDEX idx_reports_search
    ON reports (kind, status, city, category);

CREATE INDEX idx_reports_author_id
    ON reports (author_id);

CREATE INDEX idx_report_keywords_keyword_id
    ON report_keywords (keyword_id);

CREATE INDEX idx_matches_status
    ON matches (status);

CREATE INDEX idx_notifications_recipient_id_is_read
    ON notifications (recipient_id, is_read);