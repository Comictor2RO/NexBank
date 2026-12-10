package com.nextbank.nexbankbackend;

import com.nextbank.nexbankbackend.shared.error.ConflictException;
import com.nextbank.nexbankbackend.shared.error.UnauthorizedException;
import com.nextbank.nexbankbackend.shared.error.ValidationException;
import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;

import java.lang.reflect.RecordComponent;
import java.util.Arrays;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = "jwt.secret=test-secret-at-least-32-bytes-long-0123456789")
class UserServiceIntegrationTest {

	private static final String PASSWORD = "Str0ng-Passw0rd!";
	private static final String INVALID_CREDENTIALS = "Invalid credentials";

	@Autowired
	private UserService userService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	// ---- helpers --------------------------------------------------------------------------------------------
	// All tests share one database and email/username are UNIQUE, so every test uses its own values.
	// The suffix is hexadecimal (0-9a-f), which respects the username rule [a-z0-9_.]{3,30}.

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private UserDto newUser(String suffix) {
		return userService.createUser(emailOf(suffix), PASSWORD, usernameOf(suffix), "John", "Doe");
	}

	private static String emailOf(String suffix) {
		return "user_" + suffix + "@test.com";
	}

	private static String usernameOf(String suffix) {
		return "user_" + suffix;
	}

	private void failLogin(String email, int times) {
		for (int i = 0; i < times; i++) {
			assertThrows(UnauthorizedException.class, () -> userService.authenticate(email, "wrong-password"));
		}
	}

	// ---- createUser -----------------------------------------------------------------------------------------

	@Test
	void createUser_savesUserWithDefaults() {
		String s = suffix();

		UserDto user = newUser(s);

		assertNotNull(user.id());
		assertNotNull(user.createdAt());
		assertEquals(emailOf(s), user.email());
		assertEquals(usernameOf(s), user.username());
		assertEquals("John", user.firstName());
		assertEquals("Doe", user.lastName());
		assertEquals("USER", user.role());
		assertEquals("ACTIVE", user.status());
		assertFalse(user.twoFactorEnabled());
		assertNull(user.emailVerifiedAt());
	}

	@Test
	void createUser_neverExposesThePasswordHash() {
		boolean exposesPassword = Arrays.stream(UserDto.class.getRecordComponents())
				.map(RecordComponent::getName)
				.anyMatch(name -> name.toLowerCase().contains("password"));

		assertFalse(exposesPassword);
	}

	@Test
	void createUser_storesAHashedPassword() {
		String s = suffix();
		newUser(s);

		String stored = jdbcTemplate.queryForObject(
				"SELECT password_hash FROM users WHERE email = ?", String.class, emailOf(s));

		assertNotNull(stored);
		assertTrue(stored.startsWith("$2"), "expected a BCrypt hash");
		assertFalse(stored.contains(PASSWORD));
	}

	@Test
	void createUser_normalizesEmailAndUsername() {
		String s = suffix();

		UserDto user = userService.createUser("  Mixed_" + s + "@Test.COM ", PASSWORD, "  Mixed_" + s + " ", "John", "Doe");

		assertEquals("mixed_" + s + "@test.com", user.email());
		assertEquals("mixed_" + s, user.username());
	}

	@Test
	void createUser_rejectsDuplicateEmail() {
		String s = suffix();
		newUser(s);

		// same email in different case: it must be normalized before the uniqueness check
		assertThrows(ConflictException.class, () ->
				userService.createUser(emailOf(s).toUpperCase(), PASSWORD, "other_" + s, "John", "Doe"));
	}

	@Test
	void createUser_rejectsDuplicateUsername() {
		String s = suffix();
		newUser(s);

		assertThrows(ConflictException.class, () ->
				userService.createUser("other_" + s + "@test.com", PASSWORD, usernameOf(s).toUpperCase(), "John", "Doe"));
	}

	@Test
	void createUser_rejectsMissingOrBlankFields() {
		String s = suffix();
		String email = emailOf(s);
		String username = usernameOf(s);

		assertThrows(ValidationException.class, () -> userService.createUser(null, PASSWORD, username, "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser("  ", PASSWORD, username, "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, null, username, "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, "  ", username, "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, PASSWORD, null, "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, PASSWORD, "  ", "John", "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, PASSWORD, username, null, "Doe"));
		assertThrows(ValidationException.class, () -> userService.createUser(email, PASSWORD, username, "John", ""));

		// nothing must have been saved by the rejected calls
		assertFalse(userService.existsByEmail(email));
	}

	// ---- authenticate ---------------------------------------------------------------------------------------

	@Test
	void authenticate_returnsTheUserWhenCredentialsAreCorrect() {
		String s = suffix();
		UserDto created = newUser(s);

		UserDto authenticated = userService.authenticate(emailOf(s), PASSWORD);

		assertEquals(created.id(), authenticated.id());
		assertEquals(emailOf(s), authenticated.email());
	}

	@Test
	void authenticate_isCaseInsensitiveOnEmail() {
		String s = suffix();
		UserDto created = newUser(s);

		UserDto authenticated = userService.authenticate("  " + emailOf(s).toUpperCase() + " ", PASSWORD);

		assertEquals(created.id(), authenticated.id());
	}

	@Test
	void authenticate_rejectsWrongPassword() {
		String s = suffix();
		newUser(s);

		assertThrows(UnauthorizedException.class, () -> userService.authenticate(emailOf(s), "wrong-password"));
	}

	@Test
	void authenticate_rejectsMissingOrBlankCredentials() {
		String s = suffix();
		newUser(s);

		assertThrows(UnauthorizedException.class, () -> userService.authenticate(null, PASSWORD));
		assertThrows(UnauthorizedException.class, () -> userService.authenticate("  ", PASSWORD));
		assertThrows(UnauthorizedException.class, () -> userService.authenticate(emailOf(s), null));
		assertThrows(UnauthorizedException.class, () -> userService.authenticate(emailOf(s), "  "));
	}

	@Test
	void authenticate_givesTheSameErrorForUnknownEmailAndWrongPassword() {
		String s = suffix();
		newUser(s);

		UnauthorizedException wrongPassword = assertThrows(UnauthorizedException.class,
				() -> userService.authenticate(emailOf(s), "wrong-password"));
		UnauthorizedException unknownEmail = assertThrows(UnauthorizedException.class,
				() -> userService.authenticate("nobody_" + s + "@test.com", PASSWORD));

		// the caller must not be able to tell which accounts exist
		assertEquals(INVALID_CREDENTIALS, wrongPassword.getMessage());
		assertEquals(wrongPassword.getMessage(), unknownEmail.getMessage());
	}

	@Test
	void authenticate_locksTheAccountAfterFiveFailedAttempts() {
		String s = suffix();
		newUser(s);

		failLogin(emailOf(s), 5);

		// even the correct password is refused while the account is locked...
		UnauthorizedException locked = assertThrows(UnauthorizedException.class,
				() -> userService.authenticate(emailOf(s), PASSWORD));
		// ...and the reply does not reveal that the account is locked
		assertEquals(INVALID_CREDENTIALS, locked.getMessage());
	}

	@Test
	void authenticate_doesNotLockBeforeFiveFailedAttempts() {
		String s = suffix();
		newUser(s);

		failLogin(emailOf(s), 4);

		assertEquals(emailOf(s), userService.authenticate(emailOf(s), PASSWORD).email());
	}

	@Test
	void authenticate_resetsTheFailedAttemptsAfterASuccessfulLogin() {
		String s = suffix();
		newUser(s);

		failLogin(emailOf(s), 4);
		userService.authenticate(emailOf(s), PASSWORD);   // resets the counter
		failLogin(emailOf(s), 4);                          // would be the 8th failure if it was not reset

		assertEquals(emailOf(s), userService.authenticate(emailOf(s), PASSWORD).email());
	}

	@Test
	void authenticate_acceptsTheUserAgainOnceTheLockHasExpired() {
		String s = suffix();
		newUser(s);
		jdbcTemplate.update(
				"UPDATE users SET failed_login_attempts = 5, locked_until = now() - interval '1 minute' WHERE email = ?",
				emailOf(s));

		assertEquals(emailOf(s), userService.authenticate(emailOf(s), PASSWORD).email());
	}

	@Test
	void authenticate_rejectsUsersThatAreNotActive() {
		for (String status : new String[]{"PENDING_VERIFICATION", "SUSPENDED", "DELETED"}) {
			String s = suffix();
			newUser(s);
			jdbcTemplate.update("UPDATE users SET status = ? WHERE email = ?", status, emailOf(s));

			UnauthorizedException error = assertThrows(UnauthorizedException.class,
					() -> userService.authenticate(emailOf(s), PASSWORD), "status " + status);
			assertEquals(INVALID_CREDENTIALS, error.getMessage(), "status " + status);
		}
	}

	// ---- findById / exists ----------------------------------------------------------------------------------

	@Test
	void findById_returnsTheCreatedUser() {
		UserDto created = newUser(suffix());

		Optional<UserDto> found = userService.findById(created.id());

		assertTrue(found.isPresent());
		assertEquals(created.id(), found.get().id());
		assertEquals(created.email(), found.get().email());
	}

	@Test
	void findById_returnsEmptyForAnUnknownId() {
		assertTrue(userService.findById(UUID.randomUUID()).isEmpty());
	}

	@Test
	void existsByEmail_andExistsByUsername_reflectTheStoredUsers() {
		String s = suffix();

		assertFalse(userService.existsByEmail(emailOf(s)));
		assertFalse(userService.existsByUsername(usernameOf(s)));

		newUser(s);

		assertTrue(userService.existsByEmail(emailOf(s)));
		assertTrue(userService.existsByUsername(usernameOf(s)));
		// case and surrounding spaces must not matter
		assertTrue(userService.existsByEmail("  " + emailOf(s).toUpperCase() + " "));
		assertTrue(userService.existsByUsername("  " + usernameOf(s).toUpperCase() + " "));
	}

	@Test
	void existsByEmail_andExistsByUsername_returnFalseForNullOrBlank() {
		assertFalse(userService.existsByEmail(null));
		assertFalse(userService.existsByEmail("  "));
		assertFalse(userService.existsByUsername(null));
		assertFalse(userService.existsByUsername("  "));
	}
}
