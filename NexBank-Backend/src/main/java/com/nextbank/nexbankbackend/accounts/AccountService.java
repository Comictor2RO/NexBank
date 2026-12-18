package com.nextbank.nexbankbackend.accounts;

import java.util.Optional;
import java.util.UUID;

// API pubblica del modulo accounts. Gli altri moduli devono usare questa
// interfaccia e non accedere mai a accounts.internal.
public interface AccountService {

	/**
	 * Crea il conto di un utente. Viene chiamato una volta, durante la registrazione.
	 *
	 * @throws com.nextbank.nexbankbackend.shared.error.ConflictException
	 *         se l'utente ha già un conto.
	 */
	AccountDto createAccountFor(UUID ownerUserId);

	/** Restituisce il conto dell'utente oppure un valore vuoto se non ne ha uno. */
	Optional<AccountDto> findByOwnerUserId(UUID ownerUserId);
}