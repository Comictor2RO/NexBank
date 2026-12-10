package com.nextbank.nexbankbackend.cards;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Le validazioni sono già pronte: GlobalExceptionHandler trasforma gli errori
// in 400 con l'elenco dei campi. nickname è facoltativo
public record CreateCardRequest(
		@NotNull(message = "currency is required")
		SupportedCurrency currency,

		@NotBlank(message = "cardholderName is required")
		@Size(max = 100, message = "cardholderName must be at most 100 characters")
		@Pattern(regexp = "^[\\p{L} .'-]*$",
				message = "cardholderName may contain only letters, spaces, dots, apostrophes and hyphens")
		String cardholderName,

		@Size(max = 50, message = "nickname must be at most 50 characters")
		String nickname
) {
}