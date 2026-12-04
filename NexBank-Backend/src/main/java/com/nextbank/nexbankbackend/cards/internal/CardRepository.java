package com.nextbank.nexbankbackend.cards.internal;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

interface CardRepository extends JpaRepository<Card, UUID> {

	// Elenco carte di un account (la più recente prima), usa l'indice cards_account_id_idx
	List<Card> findAllByAccountIdOrderByCreatedAtDesc(UUID accountId);

	// Controllo di ownership: Il service non cercherà mai una carta solo per ID,
	// la cerca sempre insieme all'account dell'utente autenticato.
	// Se l'ID appartiene ad altri, res = vuoto e si risponde 404 così nessuno può
	// leggere o bloccare la carta di un altro cambiando l'UUID nell'URL
	Optional<Card> findByIdAndAccountId(UUID id, UUID accountId);
}