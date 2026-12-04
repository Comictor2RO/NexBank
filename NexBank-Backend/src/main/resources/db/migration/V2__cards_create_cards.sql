-- Virtual cards. Each card belongs to one account and has its own currency and balance.
-- account_id references the accounts module by ID only: no foreign key on purpose,
-- modules do not share tables (see BACKEND_ARCHITECTURE.md).
-- The full card number is never stored in clear: pan_encrypted holds the encrypted PAN,
-- pan_fingerprint an HMAC used to guarantee uniqueness. The CVV is never stored.

-- VARCHAR(3) e non CHAR perche' Hibernate in modalità validate può rifiutare CHAR quando l'Entity usa String
CREATE TABLE cards (
	id					UUID						PRIMARY KEY,
	account_id			UUID						NOT NULL,
	currency			VARCHAR(3)					NOT NULL,
	balance				NUMERIC(19, 4)				NOT NULL DEFAULT 0,
	pan_encrypted		TEXT						NOT NULL,
	pan_fingerprint		VARCHAR(64)					NOT NULL UNIQUE,
	last_four			VARCHAR(4)					NOT NULL,
	expiration_month	SMALLINT					NOT NULL,
	expiration_year		SMALLINT					NOT NULL,
	cardholder_name		VARCHAR(100)				NOT NULL,
	nickname			VARCHAR(50),
	status				VARCHAR(20)					NOT NULL,
	created_at			TIMESTAMP WITH TIME ZONE	NOT NULL,
	updated_at			TIMESTAMP WITH TIME ZONE	NOT NULL,
	version				BIGINT						NOT NULL,
	-- rete di sicurezza. Anche se un bug in Java prova a portare il saldo sotto zero, il DB rifiuta l'operazione
	CONSTRAINT cards_balance_non_negative CHECK (balance >= 0)
);

CREATE INDEX cards_account_id_idx ON cards (account_id);