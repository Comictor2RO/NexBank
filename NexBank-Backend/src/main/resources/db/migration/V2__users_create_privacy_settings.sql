CREATE TABLE user_privacy_settings(
    user_id                 UUID        PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    show_full_name          BOOLEAN     NOT NULL DEFAULT FALSE,
    show_email              BOOLEAN     NOT NULL DEFAULT FALSE,
    show_phone              BOOLEAN     NOT NULL DEFAULT FALSE,
    show_avatar             BOOLEAN     NOT NULL DEFAULT FALSE,
    searchable_by_username  BOOLEAN     NOT NULL DEFAULT TRUE
);
