-- Conti bancari. Un conto per utente, creato durante la registrazione.
-- owner_user_id fa riferimento all'ID utente gestito dal modulo auth/users.
-- Non viene creata una chiave esterna perché i moduli non condividono le tabelle (vedi BACKEND_ARCHITECTURE.md).

CREATE TABLE accounts (
	id				UUID						PRIMARY KEY,
	owner_user_id	UUID						NOT NULL UNIQUE,
	status			VARCHAR(20)					NOT NULL,
	created_at		TIMESTAMP WITH TIME ZONE	NOT NULL,
	updated_at		TIMESTAMP WITH TIME ZONE	NOT NULL,
	version			BIGINT						NOT NULL
);