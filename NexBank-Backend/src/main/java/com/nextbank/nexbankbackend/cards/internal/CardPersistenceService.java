package com.nextbank.nexbankbackend.cards.internal;

import com.nextbank.nexbankbackend.cards.CardDto;
import lombok.RequiredArgsConstructor;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
class CardPersistenceService {

	private static final String PAN_FINGERPRINT_CONSTRAINT = "cards_pan_fingerprint_key";
	private final CardRepository cardRepository;
	private final CardMapper cardMapper;

	 // REQUIRES_NEW: Ogni invocazione utilizza una nuova transazione, così un eventuale errore
	 // di integrità non compromette i tentativi successivi*/
	@Transactional(propagation = Propagation.REQUIRES_NEW)
	// persist() apre una transazione indipendente
	public CardDto persist(Card card) {
		// saveAndFlush() forza l'esecuzione dell'INSERT prima del ritorno, permettendo
		// al chiamante di intercettare eventuali violazioni dei vincoli UNIQUE
		Card savedCard = cardRepository.saveAndFlush(card);
		return (cardMapper.toDto(savedCard));
	}
	 // Verifica se l'errore di integrità è causato esclusivamente dalla collisione del PAN fingerprint
	static boolean isPanFingerprintCollision(
			DataIntegrityViolationException exception) {

		Throwable cause = exception;

		while (cause != null) {
			if (cause instanceof ConstraintViolationException violation) {
				return (PAN_FINGERPRINT_CONSTRAINT.equals(violation.getConstraintName()));
			}
			cause = cause.getCause();
		}
		return (false);
	}
}
