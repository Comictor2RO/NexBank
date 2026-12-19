package com.nextbank.nexbankbackend;

import com.jayway.jsonpath.JsonPath;
import com.nextbank.nexbankbackend.accounts.AccountService;
import com.nextbank.nexbankbackend.shared.security.JwtService;
import com.nextbank.nexbankbackend.users.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.UUID;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-level tests for /api/auth: register, login and refresh.
 * Unlike the /api/users tests, the tokens here come from a real login.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerIntegrationTest {

	private static final String PASSWORD = "Str0ng-Passw0rd!";
	private static final String REGISTER = "/api/auth/register";
	private static final String LOGIN = "/api/auth/login";
	private static final String REFRESH = "/api/auth/refresh";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private AccountService accountService;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private JdbcTemplate jdbcTemplate;

	// ---- helpers --------------------------------------------------------------------------------------------
	// All tests share one database and email/username are UNIQUE, so every test uses its own values.

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private static String emailOf(String s) {
		return "auth_" + s + "@test.com";
	}

	private static String registerJson(String s) {
		return """
				{"email":"%s","password":"%s","username":"auth_%s","firstName":"John","lastName":"Doe"}
				""".formatted(emailOf(s), PASSWORD, s);
	}

	private static String loginJson(String email, String password) {
		return "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}";
	}

	private ResultActions postJson(String url, String json) throws Exception {
		return mockMvc.perform(post(url).contentType(MediaType.APPLICATION_JSON).content(json));
	}

	private static String read(ResultActions result, String path) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), path);
	}

	/** Registers a user through the API and returns its id. */
	private UUID register(String s) throws Exception {
		ResultActions result = postJson(REGISTER, registerJson(s)).andExpect(status().isCreated());
		return UUID.fromString(read(result, "$.id"));
	}

	private ResultActions login(String s) throws Exception {
		return postJson(LOGIN, loginJson(emailOf(s), PASSWORD));
	}

	private void suspend(String s) {
		jdbcTemplate.update("UPDATE users SET status = 'SUSPENDED' WHERE email = ?", emailOf(s));
	}

	// ---- register -------------------------------------------------------------------------------------------

	@Test
	void register_createsTheUserAndTheBankAccount() throws Exception {
		String s = suffix();

		ResultActions result = postJson(REGISTER, registerJson(s))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(emailOf(s)))
				.andExpect(jsonPath("$.username").value("auth_" + s))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.status").value("ACTIVE"));

		UUID id = UUID.fromString(read(result, "$.id"));
		assertTrue(userService.findById(id).isPresent());
		assertTrue(accountService.findByOwnerUserId(id).isPresent(), "registration must create the bank account");
	}

	@Test
	void register_doesNotReturnTokensOrPasswordData() throws Exception {
		postJson(REGISTER, registerJson(suffix()))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.accessToken").doesNotExist())
				.andExpect(jsonPath("$.refreshToken").doesNotExist())
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void register_normalizesTheCaseOfTheEmail() throws Exception {
		String s = suffix();
		String json = registerJson(s).replace(emailOf(s), "Auth_" + s + "@TEST.com");

		postJson(REGISTER, json)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.email").value(emailOf(s)));
	}

	@Test
	void register_rejectsAnEmailWithSurroundingSpaces() throws Exception {
		String s = suffix();
		String json = registerJson(s).replace(emailOf(s), "  " + emailOf(s) + " ");

		// the email format check runs before the service normalizes, so spaces are a validation error
		postJson(REGISTER, json)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("email")));
		assertFalse(userService.existsByEmail(emailOf(s)));
	}

	@Test
	void register_rejectsAnEmailThatIsAlreadyUsed() throws Exception {
		String s = suffix();
		register(s);
		// same email (different case), different username
		String json = registerJson(s).replace(emailOf(s), emailOf(s).toUpperCase()).replace("auth_" + s, "other_" + s);

		postJson(REGISTER, json)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Email already exists"));
	}

	@Test
	void register_rejectsAUsernameThatIsAlreadyUsed() throws Exception {
		String s = suffix();
		register(s);
		// same username, different email
		String json = registerJson(s).replace(emailOf(s), "other_" + s + "@test.com");

		postJson(REGISTER, json)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Username already exists"));
	}

	@Test
	void register_rejectsInvalidInputAndNamesEveryField() throws Exception {
		postJson(REGISTER, """
				{"email":"not-an-email","password":"short","username":"a!","firstName":"","lastName":""}
				""")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors[*].field")
						.value(hasItems("email", "password", "username", "firstName", "lastName")));
	}

	@Test
	void register_rejectsAPasswordLongerThanBcryptAllows() throws Exception {
		String s = suffix();
		String json = registerJson(s).replace(PASSWORD, "a".repeat(73));

		// must be a clean 400, not a 500 from the encoder
		postJson(REGISTER, json)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("password")));
		assertFalse(userService.existsByEmail(emailOf(s)));
	}

	@Test
	void register_rejectsMissingFields() throws Exception {
		postJson(REGISTER, "{}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[*].field")
						.value(hasItems("email", "password", "username", "firstName", "lastName")));
	}

	@Test
	void register_rejectsMalformedJson() throws Exception {
		postJson(REGISTER, "{not valid json")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Malformed request body"));
	}

	// ---- login ----------------------------------------------------------------------------------------------

	@Test
	void login_returnsAnAccessTokenAndARefreshToken() throws Exception {
		String s = suffix();
		register(s);

		login(s)
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty());
	}

	@Test
	void login_producesATokenThatOpensProtectedEndpoints() throws Exception {
		String s = suffix();
		register(s);
		String accessToken = read(login(s), "$.accessToken");

		// register -> login -> use the token, with nothing minted by hand
		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + accessToken))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value(emailOf(s)));
	}

	@Test
	void login_isCaseInsensitiveOnTheEmail() throws Exception {
		String s = suffix();
		register(s);

		postJson(LOGIN, loginJson("  " + emailOf(s).toUpperCase() + " ", PASSWORD))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty());
	}

	@Test
	void login_withAWrongPasswordReturns401() throws Exception {
		String s = suffix();
		register(s);

		postJson(LOGIN, loginJson(emailOf(s), "wrong-password"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials"))
				.andExpect(jsonPath("$.accessToken").doesNotExist());
	}

	@Test
	void login_givesTheSameAnswerForAnUnknownEmailAndAWrongPassword() throws Exception {
		String s = suffix();
		register(s);

		String wrongPassword = read(postJson(LOGIN, loginJson(emailOf(s), "wrong-password"))
				.andExpect(status().isUnauthorized()), "$.message");
		String unknownEmail = read(postJson(LOGIN, loginJson("nobody_" + s + "@test.com", PASSWORD))
				.andExpect(status().isUnauthorized()), "$.message");

		// the caller must not be able to tell which accounts exist
		assertEquals(wrongPassword, unknownEmail);
	}

	@Test
	void login_locksTheAccountAfterFiveFailedAttempts() throws Exception {
		String s = suffix();
		register(s);

		for (int i = 0; i < 5; i++) {
			postJson(LOGIN, loginJson(emailOf(s), "wrong-password")).andExpect(status().isUnauthorized());
		}

		// even the correct password is refused while the account is locked
		login(s).andExpect(status().isUnauthorized());
	}

	@Test
	void login_rejectsBlankFields() throws Exception {
		postJson(LOGIN, "{\"email\":\"\",\"password\":\"\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("email", "password")));
	}

	@Test
	void login_isRefusedForADeletedAccount() throws Exception {
		String s = suffix();
		UUID id = register(s);
		userService.deleteUser(id, PASSWORD);

		login(s).andExpect(status().isUnauthorized());
	}

	@Test
	void login_isRefusedForASuspendedAccount() throws Exception {
		String s = suffix();
		register(s);
		suspend(s);

		login(s).andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials"));
	}

	// ---- refresh --------------------------------------------------------------------------------------------

	@Test
	void refresh_returnsANewPairOfTokensThatWorks() throws Exception {
		String s = suffix();
		register(s);
		String refreshToken = read(login(s), "$.refreshToken");

		ResultActions result = postJson(REFRESH, "{\"refreshToken\":\"" + refreshToken + "\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.accessToken").isNotEmpty())
				.andExpect(jsonPath("$.refreshToken").isNotEmpty());

		String newAccessToken = read(result, "$.accessToken");
		mockMvc.perform(get("/api/users/me").header("Authorization", "Bearer " + newAccessToken))
				.andExpect(status().isOk());
	}

	@Test
	void refresh_rejectsAnAccessTokenUsedAsARefreshToken() throws Exception {
		String s = suffix();
		register(s);
		String accessToken = read(login(s), "$.accessToken");

		postJson(REFRESH, "{\"refreshToken\":\"" + accessToken + "\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid refresh token"));
	}

	@Test
	void refresh_rejectsAGarbageToken() throws Exception {
		postJson(REFRESH, "{\"refreshToken\":\"not-a-real-token\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid refresh token"));
	}

	@Test
	void refresh_rejectsABlankToken() throws Exception {
		postJson(REFRESH, "{\"refreshToken\":\"  \"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[*].field").value(hasItems("refreshToken")));
	}

	@Test
	void refresh_isRefusedForADeletedAccount() throws Exception {
		String s = suffix();
		UUID id = register(s);
		String refreshToken = read(login(s), "$.refreshToken");
		userService.deleteUser(id, PASSWORD);

		postJson(REFRESH, "{\"refreshToken\":\"" + refreshToken + "\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid refresh token"));
	}

	@Test
	void refresh_saysTheSameThingForASuspendedAccountAsForABadToken() throws Exception {
		String s = suffix();
		register(s);
		String refreshToken = read(login(s), "$.refreshToken");
		suspend(s);

		// the message must not reveal that the token itself is fine
		postJson(REFRESH, "{\"refreshToken\":\"" + refreshToken + "\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid refresh token"));
	}

	@Test
	void refresh_rejectsATokenForAUserThatDoesNotExist() throws Exception {
		String refreshToken = jwtService.generateRefreshToken(UUID.randomUUID().toString());

		postJson(REFRESH, "{\"refreshToken\":\"" + refreshToken + "\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid refresh token"));
	}
}
