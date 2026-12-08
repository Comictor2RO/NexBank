package com.nextbank.nexbankbackend.accounts.internal;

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

import java.time.Instant;
import java.util.UUID;

// collega classe alla tabella accounts del database
@Entity
@Table(name = "accounts")

@Getter
//Hibernate richiede un costruttore vuoto = lo rendiamo non pubblico così il codice normale non crea account vuoti
@NoArgsConstructor(access = AccessLevel.PROTECTED)
class Account {

	// l'ID lo genera il codice, non il database
	@Id
	private UUID id;

	// owner e data di creazione non cambiano mai dopo l'inserimento
	@Column(name = "owner_user_id", nullable = false, unique = true, updatable = false)
	private UUID ownerUserId;// Il costruttore con ownerUserId è l'unico modo di creare un account valido

	@Enumerated(EnumType.STRING)// salva "ACTIVE" come testo, non come numero = se si cambia l'enum i dati restano corretti
	@Column(nullable = false, length = 20)
	private AccountStatus status;

	@Column(name = "created_at", nullable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "updated_at", nullable = false)
	private Instant updatedAt;

	// Hibernate incrementa il numero a ogni modifica. Se due richieste modificano
	// lo stesso account insieme, la seconda fallisce invece di sovrascrivere
	@Version
	private Long version;

	Account(UUID ownerUserId) {
		this.id = UUID.randomUUID();
		this.ownerUserId = ownerUserId;
		this.status = AccountStatus.ACTIVE;
		this.createdAt = Instant.now();
		this.updatedAt = this.createdAt;
	}
}