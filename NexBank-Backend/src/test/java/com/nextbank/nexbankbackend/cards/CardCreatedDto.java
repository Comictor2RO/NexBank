package com.nextbank.nexbankbackend.cards;

// Viene restituito una sola volta, al momento della creazione della carta.
// È l'unico momento in cui il numero completo e il CVV escono dal modulo: il CVV
// non viene mai memorizzato e il numero viene memorizzato in forma crittografata.
public record CardCreatedDto(CardDto card, String cardNumber, String cvv) {

	// Non stampare mai i valori sensibili, per evitare che finiscano nei log.
	@Override
	public String toString() {
		return ("CardCreatedDto[card=" + card + ", cardNumber=****, cvv=***]");
	}
}