package com.nextbank.nexbankbackend.accounts.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

// Primo tipo = entity, secondo = tipo dell'ID
interface AccountRepository extends JpaRepository<Account, UUID> {

	Optional<Account> findByOwnerUserId(UUID ownerUserId);// Spring legge il nome del metodo e genera la query
	boolean existsByOwnerUserId(UUID ownerUserId);// serve per rifiutare un secondo account per lo stesso utente
}