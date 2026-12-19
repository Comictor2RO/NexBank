ALTER TABLE user_privacy_settings
    DROP COLUMN show_full_name,
    DROP COLUMN show_email,
    DROP COLUMN show_phone,
    DROP COLUMN show_avatar;

INSERT INTO user_privacy_settings (user_id)
SELECT id FROM users ON CONFLICT (user_id) DO NOTHING;