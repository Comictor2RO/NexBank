package com.nextbank.nexbankbackend.cards.internal;

import org.junit.jupiter.api.Test;
import java.util.Arrays;
import java.util.Base64;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CardCryptoTest {

	private static final String PAN = "9999991234567893";

	private static String key(int length, int fill) {
		byte[] bytes = new byte[length];
		Arrays.fill(bytes, (byte) fill);
		return (Base64.getEncoder().encodeToString(bytes));
	}

	private final CardCrypto crypto = new CardCrypto(key(32, 1), key(32, 2));

	@Test
	void encryptThenDecrypt_returnsOriginal() {
		assertEquals(PAN, crypto.decrypt(crypto.encrypt(PAN)));
	}

	@Test
	void encrypt_usesRandomIv_soSameInputGivesDifferentOutput() {
		assertNotEquals(crypto.encrypt(PAN), crypto.encrypt(PAN));
	}

	@Test
	void encrypt_doesNotLeakPlaintext() {
		assertFalse(crypto.encrypt(PAN).contains(PAN));
	}

	@Test
	void decrypt_rejectsTamperedData() {
		byte[] data = Base64.getDecoder().decode(crypto.encrypt(PAN));
		data[data.length - 1] ^= 1;
		String tampered = Base64.getEncoder().encodeToString(data);

		assertThrows(IllegalStateException.class, () -> crypto.decrypt(tampered));
	}

	@Test
	void decrypt_rejectsDataEncryptedWithAnotherKey() {
		CardCrypto other = new CardCrypto(key(32, 9), key(32, 2));

		assertThrows(IllegalStateException.class, () -> crypto.decrypt(other.encrypt(PAN)));
	}

	@Test
	void fingerprint_isDeterministicAndSixtyFourHexChars() {
		String fingerprint = crypto.fingerprint(PAN);

		assertEquals(fingerprint, crypto.fingerprint(PAN));
		assertEquals(64, fingerprint.length());
		assertTrue(fingerprint.matches("[0-9a-f]{64}"));
	}

	@Test
	void fingerprint_changesWithInputAndWithKey() {
		CardCrypto otherKey = new CardCrypto(key(32, 1), key(32, 7));

		assertNotEquals(crypto.fingerprint(PAN), crypto.fingerprint("9999991234567894"));
		assertNotEquals(crypto.fingerprint(PAN), otherKey.fingerprint(PAN));
	}

	@Test
	void constructor_rejectsWeakKeys() {
		assertThrows(IllegalStateException.class, () -> new CardCrypto(key(16, 1), key(32, 2)));
		assertThrows(IllegalStateException.class, () -> new CardCrypto(key(32, 1), key(16, 2)));
	}
}