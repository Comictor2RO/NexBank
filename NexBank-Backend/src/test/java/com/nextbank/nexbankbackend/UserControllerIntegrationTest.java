package com.nextbank.nexbankbackend;

import com.nextbank.nexbankbackend.shared.security.JwtService;
import com.nextbank.nexbankbackend.users.UserDto;
import com.nextbank.nexbankbackend.users.UserService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * HTTP-level tests for /api/users/me: security, validation and error format.
 * No login exists yet, so every request carries a token minted directly with JwtService.
 */
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class UserControllerIntegrationTest {

	private static final String PASSWORD = "Str0ng-Passw0rd!";
	private static final String ME = "/api/users/me";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserService userService;

	@Autowired
	private JwtService jwtService;

	// ---- helpers --------------------------------------------------------------------------------------------
	// All tests share one database and email/username are UNIQUE, so every test uses its own values.

	private static String suffix() {
		return UUID.randomUUID().toString().substring(0, 8);
	}

	private UserDto newUser(String suffix) {
		return userService.createUser("user_" + suffix + "@test.com", PASSWORD, "user_" + suffix, "John", "Doe");
	}

	private String tokenFor(UUID userId) {
		return jwtService.generateAccessToken(userId.toString(), List.of("USER"));
	}

	private static String bearer(String token) {
		return "Bearer " + token;
	}

	private ResultActions getMe(String token) throws Exception {
		return mockMvc.perform(get(ME).header("Authorization", bearer(token)));
	}

	private ResultActions patchMe(String token, String json) throws Exception {
		return mockMvc.perform(patch(ME)
				.header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	private ResultActions deleteMe(String token, String json) throws Exception {
		return mockMvc.perform(delete(ME)
				.header("Authorization", bearer(token))
				.contentType(MediaType.APPLICATION_JSON)
				.content(json));
	}

	// ---- security -------------------------------------------------------------------------------------------

	@Test
	void everyEndpointRequiresAToken() throws Exception {
		mockMvc.perform(get(ME)).andExpect(status().isUnauthorized());
		mockMvc.perform(patch(ME).contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(delete(ME).contentType(MediaType.APPLICATION_JSON).content("{\"password\":\"x\"}"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void anInvalidTokenIsRejected() throws Exception {
		getMe("not-a-real-token").andExpect(status().isUnauthorized());
	}

	@Test
	void aRefreshTokenCannotBeUsedAsAnAccessToken() throws Exception {
		UserDto user = newUser(suffix());
		String refreshToken = jwtService.generateRefreshToken(user.id().toString());

		getMe(refreshToken).andExpect(status().isUnauthorized());
	}

	// ---- GET /me --------------------------------------------------------------------------------------------

	@Test
	void getMe_returnsTheProfileOfTheTokenOwner() throws Exception {
		String s = suffix();
		UserDto user = newUser(s);

		getMe(tokenFor(user.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(user.id().toString()))
				.andExpect(jsonPath("$.email").value("user_" + s + "@test.com"))
				.andExpect(jsonPath("$.username").value("user_" + s))
				.andExpect(jsonPath("$.firstName").value("John"))
				.andExpect(jsonPath("$.role").value("USER"))
				.andExpect(jsonPath("$.status").value("ACTIVE"));
	}

	@Test
	void getMe_neverExposesPasswordData() throws Exception {
		UserDto user = newUser(suffix());

		getMe(tokenFor(user.id()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.passwordHash").doesNotExist())
				.andExpect(jsonPath("$.failedLoginAttempts").doesNotExist())
				.andExpect(jsonPath("$.lockedUntil").doesNotExist());
	}

	@Test
	void getMe_returns404WhenTheTokenBelongsToAnUnknownUser() throws Exception {
		getMe(tokenFor(UUID.randomUUID()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.message").value("User not found"));
	}

	// ---- PATCH /me ------------------------------------------------------------------------------------------

	@Test
	void patchMe_updatesTheProfile() throws Exception {
		String s = suffix();
		UserDto user = newUser(s);

		patchMe(tokenFor(user.id()), """
				{"username":"new_%s","firstName":"Jane","lastName":"Smith",
				 "phone":"+40712345678","dateOfBirth":"1990-05-17"}
				""".formatted(s))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.username").value("new_" + s))
				.andExpect(jsonPath("$.firstName").value("Jane"))
				.andExpect(jsonPath("$.lastName").value("Smith"))
				.andExpect(jsonPath("$.phone").value("+40712345678"))
				.andExpect(jsonPath("$.dateOfBirth").value("1990-05-17"));
	}

	@Test
	void patchMe_changesOnlyTheFieldsThatAreSent() throws Exception {
		String s = suffix();
		UserDto user = newUser(s);

		patchMe(tokenFor(user.id()), "{\"firstName\":\"Jane\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("Jane"))
				.andExpect(jsonPath("$.lastName").value("Doe"))
				.andExpect(jsonPath("$.username").value("user_" + s));
	}

	@Test
	void patchMe_acceptsAnEmptyBody() throws Exception {
		UserDto user = newUser(suffix());

		patchMe(tokenFor(user.id()), "{}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.firstName").value("John"));
	}

	@Test
	void patchMe_rejectsInvalidFieldsAndNamesEachOne() throws Exception {
		UserDto user = newUser(suffix());

		patchMe(tokenFor(user.id()), "{\"username\":\"a!\",\"phone\":\"123\",\"dateOfBirth\":\"2999-01-01\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.message").value("Validation failed"))
				.andExpect(jsonPath("$.fieldErrors.length()").value(3))
				.andExpect(jsonPath("$.fieldErrors[*].field")
						.value(containsInAnyOrder("username", "phone", "dateOfBirth")));
	}

	@Test
	void patchMe_rejectsMalformedJson() throws Exception {
		UserDto user = newUser(suffix());

		patchMe(tokenFor(user.id()), "{not valid json")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Malformed request body"));
	}

	@Test
	void patchMe_rejectsAValueThatCannotBeConverted() throws Exception {
		UserDto user = newUser(suffix());

		patchMe(tokenFor(user.id()), "{\"dateOfBirth\":\"not-a-date\"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.message").value("Malformed request body"));
	}

	@Test
	void patchMe_returns409WhenTheUsernameBelongsToAnotherUser() throws Exception {
		String first = suffix();
		String second = suffix();
		newUser(first);
		UserDto other = newUser(second);

		patchMe(tokenFor(other.id()), "{\"username\":\"user_" + first + "\"}")
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.message").value("Username already exists"));
	}

	@Test
	void patchMe_ignoresAttemptsToChangeTheEmailOrThePassword() throws Exception {
		String s = suffix();
		UserDto user = newUser(s);

		patchMe(tokenFor(user.id()), "{\"email\":\"hacker@test.com\",\"password\":\"abc\",\"role\":\"ADMIN\"}")
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("user_" + s + "@test.com"))
				.andExpect(jsonPath("$.role").value("USER"));
		// the original password still works
		assertEquals(user.id(), userService.authenticate("user_" + s + "@test.com", PASSWORD).id());
	}

	@Test
	void patchMe_onlyTouchesTheOwnerOfTheToken() throws Exception {
		UserDto owner = newUser(suffix());
		UserDto bystander = newUser(suffix());

		patchMe(tokenFor(owner.id()), "{\"firstName\":\"Changed\"}").andExpect(status().isOk());

		assertEquals("John", userService.findById(bystander.id()).orElseThrow().firstName());
	}

	// ---- DELETE /me -----------------------------------------------------------------------------------------

	@Test
	void deleteMe_withTheCorrectPasswordReturns204AndDeletesTheAccount() throws Exception {
		UserDto user = newUser(suffix());

		deleteMe(tokenFor(user.id()), "{\"password\":\"" + PASSWORD + "\"}")
				.andExpect(status().isNoContent());

		assertEquals("DELETED", userService.findById(user.id()).orElseThrow().status());
	}

	@Test
	void deleteMe_withAWrongPasswordReturns401AndKeepsTheAccount() throws Exception {
		UserDto user = newUser(suffix());

		deleteMe(tokenFor(user.id()), "{\"password\":\"wrong-password\"}")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.message").value("Invalid credentials"));

		assertEquals("ACTIVE", userService.findById(user.id()).orElseThrow().status());
	}

	@Test
	void deleteMe_withABlankPasswordReturns400() throws Exception {
		UserDto user = newUser(suffix());

		deleteMe(tokenFor(user.id()), "{\"password\":\"  \"}")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors[0].field").value("password"));

		assertEquals("ACTIVE", userService.findById(user.id()).orElseThrow().status());
	}

	@Test
	void deleteMe_withoutABodyReturns400() throws Exception {
		UserDto user = newUser(suffix());

		mockMvc.perform(delete(ME).header("Authorization", bearer(tokenFor(user.id()))))
				.andExpect(status().isBadRequest());

		assertEquals("ACTIVE", userService.findById(user.id()).orElseThrow().status());
	}

	@Test
	void deleteMe_onlyDeletesTheOwnerOfTheToken() throws Exception {
		UserDto owner = newUser(suffix());
		UserDto bystander = newUser(suffix());

		deleteMe(tokenFor(owner.id()), "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());

		assertEquals("ACTIVE", userService.findById(bystander.id()).orElseThrow().status());
	}

	@Test
	void aDeletedAccountCannotBeUsedAgainWithItsOldToken() throws Exception {
		UserDto user = newUser(suffix());
		String token = tokenFor(user.id());
		deleteMe(token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isNoContent());

		// the token is still cryptographically valid, but the account is gone
		patchMe(token, "{\"firstName\":\"Jane\"}").andExpect(status().isUnauthorized());
		deleteMe(token, "{\"password\":\"" + PASSWORD + "\"}").andExpect(status().isUnauthorized());
	}
}
