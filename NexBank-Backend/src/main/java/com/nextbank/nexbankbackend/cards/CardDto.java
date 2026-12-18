package com.nextbank.nexbankbackend.cards;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

// Nota: status è String, l'enum CardStatus è privato in internal
public record CardDto(
		UUID id,
		UUID accountId,
		SupportedCurrency currency,
		BigDecimal balance,
		String lastFour,
		int expirationMonth,
		int expirationYear,
		String cardholderName,
		String nickname,
		String status,
		Instant createdAt
) {
}