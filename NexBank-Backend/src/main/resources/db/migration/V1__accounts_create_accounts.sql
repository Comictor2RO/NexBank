-- Bank accounts. One account per user, created at registration.
-- owner_user_id references the user id owned by the auth/users module.
-- No foreign key on purpose: modules do not share tables (see BACKEND_ARCHITECTURE.md).

CREATE TABLE accounts (
	id				UUID						PRIMARY KEY,
	owner_user_id	UUID						NOT NULL UNIQUE,
	status			VARCHAR(20)					NOT NULL,
	created_at		TIMESTAMP WITH TIME ZONE	NOT NULL,
	updated_at		TIMESTAMP WITH TIME ZONE	NOT NULL,
	version			BIGINT						NOT NULL
);