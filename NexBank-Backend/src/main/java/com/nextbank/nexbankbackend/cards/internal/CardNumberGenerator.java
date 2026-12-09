package com.nextbank.nexbankbackend.cards.internal;

import org.springframework.stereotype.Component;
import java.security.SecureRandom;

// Generates 16-digit card numbers: a fixed NexBank prefix, random digits and a Luhn check digit.
// The prefix is reserved to the simulation so a generated number cannot match a real card.
@Component
class CardNumberGenerator {

	static final String PREFIX = "999999";
	private static final int PAYLOAD_LENGTH = 15;

	// SecureRandom anziche' Random o Math.random() perche' i numeri non devono essere prevedibili
	private final SecureRandom random = new SecureRandom();

	String generate() {
		StringBuilder number = new StringBuilder(PREFIX);
		while (number.length() < PAYLOAD_LENGTH) {
			number.append(random.nextInt(10));
		}
		number.append(luhnCheckDigit(number));
		return (number.toString());
	}

	// Check digit to append to a payload (the number without its last digit)
	static int luhnCheckDigit(CharSequence payload) {
		int sum = luhnSum(payload, true);
		return ((10 - sum % 10) % 10);
	}

	// True if the full number (check digit included) passes the Luhn check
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