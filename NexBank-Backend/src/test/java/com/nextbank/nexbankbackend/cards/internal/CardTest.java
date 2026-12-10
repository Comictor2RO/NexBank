
package com.nextbank.nexbankbackend.cards.internal;

import com.nextbank.nexbankbackend.cards.SupportedCurrency;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardTest {
	private Card createCard() {
		return createCard(Clock.systemUTC());
	}

	private Card createCard(Clock clock) {
		return new Card(
				UUID.randomUUID(),
				SupportedCurrency.EUR,
				"encrypted-pan",
				"a".repeat(64),
				"1234",
				(short) 12,
				(short) 2030,
				"Mario Rossi",
				"Personal card",
				clock
		);
	}

	@Test
	void constructor_initializesCardAsActive() {
		Card card = createCard();
		assertEquals(CardStatus.ACTIVE, card.getStatus());
		assertEquals(BigDecimal.ZERO, card.getBalance());
	}

	@Test
	void block_changesStatusToBlocked() {
		MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
		Card card = createCard(clock);
		var previousUpdatedAt = card.getUpdatedAt();
		clock.advanceBySeconds(1);
		card.block();
		assertEquals(CardStatus.BLOCKED, card.getStatus());
		assertTrue(card.getUpdatedAt().isAfter(previousUpdatedAt));
	}

	@Test
	void unblock_changesStatusToActive() {
		MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
		Card card = createCard(clock);
		card.block();
		var previousUpdatedAt = card.getUpdatedAt();
		clock.advanceBySeconds(1);
		card.unblock();
		assertEquals(CardStatus.ACTIVE, card.getStatus());
		assertTrue(card.getUpdatedAt().isAfter(previousUpdatedAt));
	}

	@Test
	void cancel_changesActiveCardToCancelled() {
		MutableClock clock = new MutableClock(Instant.parse("2026-01-01T00:00:00Z"));
		Card card = createCard(clock);
		var previousUpdatedAt = card.getUpdatedAt();
		clock.advanceBySeconds(1);
		card.cancel();
		assertEquals(CardStatus.CANCELLED, card.getStatus());
		assertTrue(card.getUpdatedAt().isAfter(previousUpdatedAt));
	}

	@Test
	void cancel_changesBlockedCardToCancelled() {
		Card card = createCard();
		card.block();
		card.cancel();
		assertEquals(CardStatus.CANCELLED, card.getStatus());
	}

	@Test
	void block_throwsExceptionWhenCardIsAlreadyBlocked() {
		Card card = createCard();
		card.block();
		assertThrows(IllegalStateException.class, card::block);
	}

	@Test
	void unblock_throwsExceptionWhenCardIsActive() {
		Card card = createCard();
		assertThrows(IllegalStateException.class, card::unblock);
	}

	@Test
	void cancel_throwsExceptionWhenCardIsAlreadyCancelled() {
		Card card = createCard();
		card.cancel();
		assertThrows(IllegalStateException.class, card::cancel);
	}

	private static final class MutableClock extends Clock {
		private Instant instant;

		private MutableClock(Instant instant) {
			this.instant = instant;
		}

		private void advanceBySeconds(long seconds) {
			instant = instant.plusSeconds(seconds);
		}

		@Override
		public ZoneId getZone() {
			return ZoneOffset.UTC;
		}

		@Override
		public Clock withZone(ZoneId zone) {
			return this;
		}

		@Override
		public Instant instant() {
			return instant;
		}
	}
}
