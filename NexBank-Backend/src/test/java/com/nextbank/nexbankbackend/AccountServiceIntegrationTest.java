package com.nextbank.nexbankbackend;

import com.nextbank.nexbankbackend.accounts.AccountDto;
import com.nextbank.nexbankbackend.accounts.AccountService;
import com.nextbank.nexbankbackend.shared.error.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
		"jwt.secret=test-secret-at-least-32-bytes-long-0123456789",
		"cards.encryption-key=${CARDS_ENCRYPTION_KEY}",
		"cards.hmac-key=${CARDS_HMAC_KEY}"
})
class AccountServiceIntegrationTest {

	@Autowired
	private AccountService accountService;

	@Test
	void createAccountFor_createsActiveAccount() {
		UUID userId = UUID.randomUUID();

		AccountDto account = accountService.createAccountFor(userId);

		assertNotNull(account.id());
		assertNotNull(account.createdAt());
		assertEquals(userId, account.ownerUserId());
		assertEquals("ACTIVE", account.status());
	}

	@Test
	void createAccountFor_rejectsSecondAccountForSameUser() {
		UUID userId = UUID.randomUUID();
		accountService.createAccountFor(userId);

		assertThrows(ConflictException.class, () -> accountService.createAccountFor(userId));
	}

	@Test
	void findByOwnerUserId_returnsEmptyWhenUserHasNoAccount() {
		Optional<AccountDto> result = accountService.findByOwnerUserId(UUID.randomUUID());

		assertTrue(result.isEmpty());
	}

	@Test
	void findByOwnerUserId_returnsTheCreatedAccount() {
		UUID userId = UUID.randomUUID();
		AccountDto created = accountService.createAccountFor(userId);

		Optional<AccountDto> found = accountService.findByOwnerUserId(userId);

		assertTrue(found.isPresent());
		assertEquals(created.id(), found.get().id());
	}
}