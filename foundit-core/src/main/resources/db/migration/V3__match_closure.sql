ALTER TABLE matches
    ADD COLUMN lost_confirmed_at  timestamptz,
    ADD COLUMN found_confirmed_at timestamptz;