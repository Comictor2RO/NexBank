package com.nextbank.nexbankbackend.cards.internal;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardSecurityCodeGeneratorTest {

	private final CardSecurityCodeGenerator generator = new CardSecurityCodeGenerator();

	@Test
	void generate_returnsThreeDigits()
	{
		String cvv = generator.generate();

		assertEquals(3, cvv.length());
		assertTrue(cvv.matches("[0-9]{3}"));
	}

	@Test
	void generate_returnsOnlyThreeDigitCodes()
	{
		for (int i = 0; i < 100; i++) {
			String cvv = generator.generate();

			assertTrue(cvv.matches("[0-9]{3}"));
		}
	}
}