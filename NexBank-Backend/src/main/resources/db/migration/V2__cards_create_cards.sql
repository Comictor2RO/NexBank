-- Carte virtuali. Ogni carta appartiene a un conto e ha valuta e saldo propri.
-- account_id fa riferimento al modulo accounts solo tramite ID: non viene creata una chiave esterna,
-- perché i moduli non condividono le tabelle (vedi BACKEND_ARCHITECTURE.md).
-- Il numero completo della carta non viene mai memorizzato in chiaro: pan_encrypted contiene il PAN cifrato,
-- pan_fingerprint è un HMAC usato per garantirne l'unicità. Il CVV non viene mai memorizzato.

-- VARCHAR(3) invece di CHAR perché Hibernate, in modalità validate, può rifiutare CHAR quando l'entità usa String.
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
	-- Rete di sicurezza: se un errore in Java prova a portare il saldo sotto zero, il database rifiuta l'operazione.
	CONSTRAINT cards_balance_non_negative CHECK (balance >= 0)
);

CREATE INDEX cards_account_id_idx ON cards (account_id);