CREATE TABLE users(
    id                      UUID                PRIMARY KEY,
    email                   VARCHAR(255)        CHECK (email = lower(email)) NOT NULL UNIQUE,
    password_hash           VARCHAR(255)        NOT NULL,
    username                VARCHAR(30)         NOT NULL UNIQUE CHECK (username ~ '^[a-z0-9_.]{3,30}$'),
    first_name              VARCHAR(100)        NOT NULL,
    last_name               VARCHAR(100)        NOT NULL,
    phone                   VARCHAR(20),
    date_of_birth           DATE,
    avatar_url              VARCHAR,
    role                    VARCHAR(20)         NOT NULL CHECK (role IN ('USER', 'ADMIN')),
    status                  VARCHAR(30)         NOT NULL CHECK (status IN ('PENDING_VERIFICATION', 'ACTIVE', 'SUSPENDED', 'DELETED')),
    email_verified_at       TIMESTAMPTZ,
    two_factor_enabled      BOOLEAN             NOT NULL DEFAULT FALSE,
    failed_login_attempts   INTEGER             NOT NULL DEFAULT 0,
    locked_until            TIMESTAMPTZ,
    created_at              TIMESTAMPTZ         NOT NULL,
    updated_at              TIMESTAMPTZ         NOT NULL
);
