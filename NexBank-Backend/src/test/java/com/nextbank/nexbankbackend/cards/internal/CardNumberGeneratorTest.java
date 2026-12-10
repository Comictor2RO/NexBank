package com.nextbank.nexbankbackend.cards.internal;

import org.junit.jupiter.api.Test;
import java.util.HashSet;
import java.util.Set;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardNumberGeneratorTest {

	private final CardNumberGenerator generator = new CardNumberGenerator();

	@Test
	void generate_returnsSixteenDigits() {
		String number = generator.generate();

		assertEquals(16, number.length());
		assertTrue(number.chars().allMatch(Character::isDigit));
	}

	@Test
	void generate_startsWithReservedPrefix() {
		assertTrue(generator.generate().startsWith(CardNumberGenerator.PREFIX));
	}

	@Test
	void generate_alwaysPassesLuhn() {
		for (int i = 0; i < 1000; i++) {
			assertTrue(CardNumberGenerator.isValid(generator.generate()));
		}
	}

	@Test
	void generate_doesNotReturnTheSameNumberEveryTime() {
		Set<String> numbers = new HashSet<>();
		for (int i = 0; i < 100; i++) {
			numbers.add(generator.generate());
		}

		assertTrue(numbers.size() > 1);
	}

	@Test
	void luhnCheckDigit_matchesKnownExample() {
		// Esempio classico di Luhn: sequenza 7992739871 -> numero completo 79927398713.
		assertEquals(3, CardNumberGenerator.luhnCheckDigit("7992739871"));
	}

	@Test
	void isValid_acceptsKnownGoodAndRejectsWrongNumbers() {
		assertTrue(CardNumberGenerator.isValid("79927398713"));
		assertFalse(CardNumberGenerator.isValid("79927398710"));
		assertFalse(CardNumberGenerator.isValid("7992739871a"));
		assertFalse(CardNumberGenerator.isValid(""));
		assertFalse(CardNumberGenerator.isValid(null));
	}
}