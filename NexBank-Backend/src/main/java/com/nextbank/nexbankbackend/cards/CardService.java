package com.nextbank.nexbankbackend.cards;

import java.util.List;
import java.util.UUID;

/** API pubblica del modulo cards. Ogni metodo riceve l'ID dell'utente autenticato:
 * il conto viene ricavato da questo ID, così l'utente può accedere solo alle proprie carte.
 * <p>Errori: {@code NotFoundException} se l'utente non ha un conto o la carta non è sua
 * (i due casi non vengono distinti intenzionalmente); {@code ConflictException} se lo stato
 * della carta non consente l'operazione.
 */
public interface CardService {

	// Crea una carta con saldo zero. È l'unica operazione che restituisce il numero e il CVV.
	CardCreatedDto createCard(UUID ownerUserId, CreateCardRequest request);

	// Le carte dell'utente, dalla più recente alla meno recente.
	List<CardDto> listCards(UUID ownerUserId);

	CardDto getCard(UUID ownerUserId, UUID cardId);

	// Da ACTIVE a BLOCKED.
	CardDto blockCard(UUID ownerUserId, UUID cardId);

	// Da BLOCKED a ACTIVE. Le carte scadute o annullate non possono essere riattivate.
	CardDto unblockCard(UUID ownerUserId, UUID cardId);

	// Operazione permanente. La riga resta nel database con stato CANCELLED.
	CardDto cancelCard(UUID ownerUserId, UUID cardId);
}