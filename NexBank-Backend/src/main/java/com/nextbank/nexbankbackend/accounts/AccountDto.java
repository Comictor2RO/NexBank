package com.nextbank.nexbankbackend.accounts;

import java.time.Instant;
import java.util.UUID;

// record = classe immutabile con costruttore, getter, equals, hashcode e toString
// generati automaticamente, ideale per DTO
public record AccountDto(
		UUID id,
		UUID ownerUserId,
		String status,// status e' stringa perche' il DTO non deve conoscere l'enum interno
		Instant createdAt
) {
}

// Niente version né updatedAt, i chiamanti non ne hanno bisogno