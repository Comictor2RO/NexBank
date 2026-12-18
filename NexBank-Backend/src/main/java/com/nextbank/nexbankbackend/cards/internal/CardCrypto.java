package com.nextbank.nexbankbackend.cards.internal;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.crypto.Cipher;
import javax.crypto.Mac;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;


// Cifra i numeri delle carte (AES-256-GCM) e ne calcola l'impronta digitale (HMAC-SHA-256).
// Le chiavi provengono dalla configurazione (variabili d'ambiente), mai dal database.
@Component
class CardCrypto {

	private static final int IV_LENGTH = 12;
	private static final int TAG_BITS = 128;
	private final SecretKey encryptionKey;
	private final SecretKey hmacKey;
	private final SecureRandom random = new SecureRandom();

	CardCrypto(@Value("${cards.encryption-key}") String encryptionKeyBase64,
				@Value("${cards.hmac-key}") String hmacKeyBase64) {
		byte[] encryption = Base64.getDecoder().decode(encryptionKeyBase64);
		if (encryption.length != 32) {
			throw new IllegalStateException("cards.encryption-key must be 32 bytes, Base64 encoded");
		}
		byte[] hmac = Base64.getDecoder().decode(hmacKeyBase64);
		if (hmac.length < 32) {
			throw new IllegalStateException("cards.hmac-key must be at least 32 bytes, Base64 encoded");
		}
		this.encryptionKey = new SecretKeySpec(encryption, "AES");
		this.hmacKey = new SecretKeySpec(hmac, "HmacSHA256");
	}

	// Restituisce Base64(iv + testo cifrato + tag). A ogni chiamata viene usato un nuovo IV casuale.
	String encrypt(String plaintext) {
		try {
			byte[] iv = new byte[IV_LENGTH];
			random.nextBytes(iv);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.ENCRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, iv));
			byte[] encrypted = cipher.doFinal(plaintext.getBytes(StandardCharsets.UTF_8));
			byte[] out = ByteBuffer.allocate(iv.length + encrypted.length).put(iv).put(encrypted).array();
			return Base64.getEncoder().encodeToString(out);
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Card encryption failed", e);
		}
	}

	// Fallisce se i dati sono stati modificati o cifrati con una chiave diversa.
	String decrypt(String encoded) {
		try {
			byte[] in = Base64.getDecoder().decode(encoded);
			Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
			cipher.init(Cipher.DECRYPT_MODE, encryptionKey, new GCMParameterSpec(TAG_BITS, in, 0, IV_LENGTH));
			byte[] plain = cipher.doFinal(in, IV_LENGTH, in.length - IV_LENGTH);
			return new String(plain, StandardCharsets.UTF_8);
		} catch (GeneralSecurityException | IllegalArgumentException e) {
			throw new IllegalStateException("Card decryption failed", e);
		}
	}

	// Impronta deterministica di 64 caratteri esadecimali, usata dal vincolo UNIQUE.
	String fingerprint(String pan) {
		try {
			Mac mac = Mac.getInstance("HmacSHA256");
			mac.init(hmacKey);
			return HexFormat.of().formatHex(mac.doFinal(pan.getBytes(StandardCharsets.UTF_8)));
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Card fingerprint failed", e);
		}
	}
}