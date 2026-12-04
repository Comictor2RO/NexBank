package com.nextbank.nexbankbackend.cards.internal;

import org.springframework.stereotype.Component;
// mai Random o Math.random(), i numeri non devono essere prevedibili
import java.security.SecureRandom;

// Genera numeri di carta di credito a 16 cifre: un prefisso NexBank fisso, cifre casuali e una cifra di controllo di Luhn.
// Il prefisso è riservato alla simulazione, pertanto un numero generato non può corrispondere a una carta reale.

// NOTA: Nella payload la cifra più a destra si raddoppia, perché la cifra di controllo
// (non raddoppiata) occuperà la posizione 1. Nel nbr completo si parte senza raddoppio
@Component
class CardNumberGenerator {

	static final String PREFIX = "999999";
	private static final int PAYLOAD_LENGTH = 15;

	private final SecureRandom random = new SecureRandom();

	String generate() {
		StringBuilder number = new StringBuilder(PREFIX);
		while (number.length() < PAYLOAD_LENGTH) {
			number.append(random.nextInt(10));
		}
		number.append(luhnCheckDigit(number));
		return (number.toString());
	}

	// Check digit da aggiungere al payload (il numero senza l'ultima cifra)
	static int luhnCheckDigit(CharSequence payload) {
		int sum = luhnSum(payload, true);
		return ((10 - sum % 10) % 10);
	}

	// True se il numero completo  (check digit included) supera il controllo di Luhn
	static boolean isValid(String number) {
		if (number == null || number.isEmpty() || !number.chars().allMatch(Character::isDigit)) {
			return (false);
		}
		return (luhnSum(number, false) % 10 == 0);
	}

	private static int luhnSum(CharSequence digits, boolean doubleRightmost) {
		int sum = 0;
		boolean doubleIt = doubleRightmost;
		for (int i = digits.length() - 1; i >= 0; i--) {
			int digit = digits.charAt(i) - '0';
			if (doubleIt) {
				digit *= 2;
				if (digit > 9) {
					digit -= 9;
				}
			}
			sum += digit;
			doubleIt = !doubleIt;
		}
		return (sum);
	}
}