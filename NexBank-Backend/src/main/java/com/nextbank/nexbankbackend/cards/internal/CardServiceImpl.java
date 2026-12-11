
package com.nextbank.nexbankbackend.cards.internal;

import com.nextbank.nexbankbackend.accounts.AccountDto;
import com.nextbank.nexbankbackend.accounts.AccountService;
import com.nextbank.nexbankbackend.cards.CardCreatedDto;
import com.nextbank.nexbankbackend.cards.CardDto;
import com.nextbank.nexbankbackend.cards.CardService;
import com.nextbank.nexbankbackend.cards.CreateCardRequest;
import com.nextbank.nexbankbackend.shared.error.ConflictException;
import com.nextbank.nexbankbackend.shared.error.NotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.Clock;
import java.time.YearMonth;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@Service
@RequiredArgsConstructor
@Transactional
class CardServiceImpl implements CardService {

	private static final int MAX_PAN_ATTEMPTS = 3;
	private static final int EXPIRATION_YEARS = 5;
	private static final Clock CLOCK = Clock.systemUTC();

	private final AccountService accountService;
	private final CardRepository cardRepository;
	private final CardMapper cardMapper;
	private final CardPersistenceService cardPersistenceService;
	private final CardNumberGenerator cardNumberGenerator;
	private final CardSecurityCodeGenerator cardSecurityCodeGenerator;
	private final CardCrypto cardCrypto;

	@Override
	public CardCreatedDto createCard(UUID ownerUserId, CreateCardRequest request) {

		AccountDto account = accountService.findByOwnerUserId(ownerUserId)
				.orElseThrow(() ->
						new NotFoundException("Account not found"));

		// AccountStatus è interno al modulo accounts: qui il servizio usa il DTO pubblico.
		if (!"ACTIVE".equals(account.status())) {
			throw new ConflictException(
					"Cards can only be created for active accounts");
		}

		YearMonth expiration = YearMonth.now(CLOCK)
				.plusYears(EXPIRATION_YEARS);

		for (int attempt = 1; attempt <= MAX_PAN_ATTEMPTS; attempt++) {

			String cardNumber = cardNumberGenerator.generate();
			String cvv = cardSecurityCodeGenerator.generate();

			String fingerprint = cardCrypto.fingerprint(cardNumber);
			String encryptedPan = cardCrypto.encrypt(cardNumber);

			Card card = new Card(
					account.id(),
					request.currency(),
					encryptedPan,
					fingerprint,
					cardNumber.substring(12),
					(short) expiration.getMonthValue(),
					(short) expiration.getYear(),
					request.cardholderName(),
					request.nickname()
			);

			try {
				CardDto savedCard = cardPersistenceService.persist(card);

				return new CardCreatedDto(
						savedCard,
						cardNumber,
						cvv
				);

			} catch (DataIntegrityViolationException exception) {

				// Si riprova solo per collisioni del fingerprint; gli altri errori vanno propagati.
				if (!CardPersistenceService.isPanFingerprintCollision(exception)) {
					throw exception;
				}

				if (attempt == MAX_PAN_ATTEMPTS) {
					throw new ConflictException(
							"Unable to generate a unique card number");
				}
			}
		}

		throw new ConflictException(
				"Unable to generate a unique card number");
	}

	@Override
	@Transactional(readOnly = true)
	public List<CardDto> listCards(UUID ownerUserId) {

		UUID accountId = getAccountId(ownerUserId);

		return cardRepository
				.findAllByAccountIdOrderByCreatedAtDesc(accountId)
				.stream()
				.map(cardMapper::toDto)
				.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public CardDto getCard(UUID ownerUserId, UUID cardId) {

		UUID accountId = getAccountId(ownerUserId);

		Card card = getOwnedCard(cardId, accountId);

		return cardMapper.toDto(card);
	}

	@Override
	public CardDto blockCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, Card::block);
	}

	@Override
	public CardDto unblockCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, Card::unblock);
	}

	@Override
	public CardDto cancelCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, Card::cancel);
	}

	private CardDto changeStatus(
			UUID ownerUserId,
			UUID cardId,
			Consumer<Card> transition) {

		UUID accountId = getAccountId(ownerUserId);

		Card card = getOwnedCard(cardId, accountId);

		try {
			transition.accept(card);
		} catch (IllegalStateException exception) {
			throw new ConflictException(exception.getMessage());
		}

		return cardMapper.toDto(card);
	}

	private UUID getAccountId(UUID ownerUserId) {

		return accountService.findByOwnerUserId(ownerUserId)
				.map(AccountDto::id)
				.orElseThrow(() ->
						new NotFoundException("Account not found"));
	}

	private Card getOwnedCard(UUID cardId, UUID accountId) {

		return cardRepository.findByIdAndAccountId(cardId, accountId)
				.orElseThrow(() ->
						new NotFoundException("Card not found"));
	}
}
