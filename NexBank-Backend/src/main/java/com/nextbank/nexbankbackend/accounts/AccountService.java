package com.nextbank.nexbankbackend.accounts;

import java.util.Optional;
import java.util.UUID;

// Public API of the accounts module. Other modules must use this
// interface and never touch accounts.internal
public interface AccountService {

	/**
	 * Creates the account of a user. Called once, at registration.
	 *
	 * @throws com.nextbank.nexbankbackend.shared.error.ConflictException
	 *         if the user already has an account
	 */
	AccountDto createAccountFor(UUID ownerUserId);

	/** Returns the account of a user, or empty if the user has none. */
	Optional<AccountDto> findByOwnerUserId(UUID ownerUserId);
}