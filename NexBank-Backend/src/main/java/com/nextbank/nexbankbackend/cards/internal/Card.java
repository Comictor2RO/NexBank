package com.nextbank.nexbankbackend.cards.internal;

import com.nextbank.nexbankbackend.cards.SupportedCurrency;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "cards")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class Card {

	@Id
	private UUID id;

	@Column(name = "account_id", nullable = false, updatable = false)
	private UUID accountId;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, updatable = false, length = 3)
	private SupportedCurrency currency;

	@Column(nullable = false, precision = 19, scale = 4)
	// parte da ZERO = niente setter, il saldo cambierà solo con metodi di dominio (trasferimenti), non da fuori
	private BigDecimal balance;

	@Column(name = "pan_encrypted", nullable = false, updatable = false)
	private String panEncrypted;

	@Column(name = "pan_fingerprint", nullable = false, unique = true, updatable = false, length = 64)
	private String panFingerprint;

	@Column(name = "last_four", nullable = false, updatable = false, length = 4)
	private String lastFour;

	// la colonna e' SMALLINT. Con int Hibernate (validate) vede INTEGER e rifiuta l'avvio con wrong column type
	@Column(name = "expiration_month", nullable = false, updatable = false)
	private short expirationMonth;
	@Column(name = "expiration_year", nullable = false, updatable = false)
	private short expirationYear;

	@Column(name = "cardholder_name", nullable = false, updatable = false, length = 100)
	private String cardholderName;

	@Column(length = 50)
	private String nickname;

	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private CardStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	@Version
	private Long version;

	private transient Clock clock = Clock.systemUTC();

	Card(UUID accountId, SupportedCurrency currency, String panEncrypted, String panFingerprint,
		 String lastFour, short expirationMonth, short expirationYear,
		 String cardholderName, String nickname) {
		this(accountId, currency, panEncrypted, panFingerprint, lastFour, expirationMonth, expirationYear,
				cardholderName, nickname, Clock.systemUTC());
	}

	Card(UUID accountId, SupportedCurrency currency, String panEncrypted, String panFingerprint,
		 String lastFour, short expirationMonth, short expirationYear,
		 String cardholderName, String nickname, Clock clock) {
		this.clock = clock;
		this.id = UUID.randomUUID();
		this.accountId = accountId;
		this.currency = currency;
		this.balance = BigDecimal.ZERO;
		this.panEncrypted = panEncrypted;
		this.panFingerprint = panFingerprint;
		this.lastFour = lastFour;
		this.expirationMonth = expirationMonth;
		this.expirationYear = expirationYear;
		this.cardholderName = cardholderName;
		this.nickname = nickname;
		this.status = CardStatus.ACTIVE;
		this.createdAt = clock.instant();
		this.updatedAt = this.createdAt;
	}

	void block() {
		if (status != CardStatus.ACTIVE) {
			throw new IllegalStateException("Only active cards can be blocked");
		}
		status = CardStatus.BLOCKED;
		updatedAt = clock.instant();
	}

	void unblock() {
		if (status != CardStatus.BLOCKED) {
			throw new IllegalStateException("Only blocked cards can be unblocked");
		}
		status = CardStatus.ACTIVE;
		updatedAt = clock.instant();
	}

	void cancel() {
		if (status != CardStatus.ACTIVE && status != CardStatus.BLOCKED) {
			throw new IllegalStateException("Only active or blocked cards can be cancelled");
		}
		status = CardStatus.CANCELLED;
		updatedAt = clock.instant();
	}
}