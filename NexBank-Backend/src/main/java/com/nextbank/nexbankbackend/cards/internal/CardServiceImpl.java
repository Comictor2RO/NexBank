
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
		AccountDto account = getActiveAccount(ownerUserId);
		YearMonth expiration = calculateExpirationDate();

		return createCardWithRetry(account, request, expiration);
	}

	private AccountDto getActiveAccount(UUID ownerUserId) {
		AccountDto account = getAccount(ownerUserId);

		// AccountStatus è interno al modulo accounts: qui il servizio usa il DTO pubblico
		if (!"ACTIVE".equals(account.status())) {
			throw new ConflictException("Cards can only be created for active accounts");
		}

		return account;
	}

	private YearMonth calculateExpirationDate() {
		return YearMonth.now(CLOCK).plusYears(EXPIRATION_YEARS);
	}

	private CardCreatedDto createCardWithRetry(
			AccountDto account,
			CreateCardRequest request,
			YearMonth expiration) {
		for (int attempt = 0; attempt < MAX_PAN_ATTEMPTS; attempt++) {
			String cardNumber = cardNumberGenerator.generate();
			String cvv = cardSecurityCodeGenerator.generate();
			Card card = buildCard(account, request, expiration, cardNumber);

			try {
				CardDto savedCard = cardPersistenceService.persist(card);
				return new CardCreatedDto(savedCard, cardNumber, cvv);
			} catch (DataIntegrityViolationException exception) {
				// Si riprova solo per collisioni del fingerprint; gli altri errori vanno propagati
				if (!CardPersistenceService.isPanFingerprintCollision(exception)) {
					throw exception;
				}
			}
		}

		throw new ConflictException("Unable to generate a unique card number");
	}

	private Card buildCard(
			AccountDto account,
			CreateCardRequest request,
			YearMonth expiration,
			String cardNumber) {
		String fingerprint = cardCrypto.fingerprint(cardNumber);
		String encryptedPan = cardCrypto.encrypt(cardNumber);

		return new Card(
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
	}

	@Override
	@Transactional(readOnly = true)
	public List<CardDto> listCards(UUID ownerUserId) {
		UUID accountId = getAccountId(ownerUserId);

		List<Card> cards = cardRepository.findAllByAccountIdOrderByCreatedAtDesc(accountId);
		List<CardDto> cardDtos = cards.stream()
				.map(cardMapper::toDto)
				.toList();

		return cardDtos;
	}

	@Override
	@Transactional(readOnly = true)
	public CardDto getCard(UUID ownerUserId, UUID cardId) {
		Card card = getOwnedCard(ownerUserId, cardId);
		return cardMapper.toDto(card);
	}

	@Override
	public CardDto blockCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, CardStatus.BLOCKED);
	}

	@Override
	public CardDto unblockCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, CardStatus.ACTIVE);
	}

	@Override
	public CardDto cancelCard(UUID ownerUserId, UUID cardId) {
		return changeStatus(ownerUserId, cardId, CardStatus.CANCELLED);
	}

	private CardDto changeStatus(UUID ownerUserId, UUID cardId, CardStatus newStatus) {
		Card card = getOwnedCard(ownerUserId, cardId);

		try {
			switch (newStatus) {
				case ACTIVE -> card.unblock();
				case BLOCKED -> card.block();
				case CANCELLED -> card.cancel();
			}
		} catch (IllegalStateException exception) {
			throw new ConflictException(exception.getMessage());
		}

		return cardMapper.toDto(card);
	}

	private UUID getAccountId(UUID ownerUserId) {
		return getAccount(ownerUserId).id();
	}

	private AccountDto getAccount(UUID ownerUserId) {
		return accountService.findByOwnerUserId(ownerUserId)
				.orElseThrow(() -> new NotFoundException("Account not found"));
	}

	private Card getOwnedCard(UUID ownerUserId, UUID cardId) {
		UUID accountId = getAccountId(ownerUserId);

		return cardRepository.findByIdAndAccountId(cardId, accountId)
				.orElseThrow(() -> new NotFoundException("Card not found"));
	}
}
