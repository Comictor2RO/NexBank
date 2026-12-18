package com.nextbank.nexbankbackend.cards.internal;

import org.springframework.stereotype.Component;
import java.security.SecureRandom;
import java.util.Locale;

// Genera CVV casuali di tre cifre.
// Il CVV viene restituito al momento della creazione della carta e non deve essere persistito.
@Component
class CardSecurityCodeGenerator {

	// Genera numeri casuali tra 0 e 999, che vengono poi formattati come stringhe di tre cifre
	private static final int UPPER_BOUND = 1000;
	// SecureRandom per evitare sequenze prevedibili
	private final SecureRandom random = new SecureRandom();

	String generate() {
			int value = random.nextInt(UPPER_BOUND);
			return (String.format(Locale.ROOT, "%03d", value));
	}
}