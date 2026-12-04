package com.example.memories_backend.feature.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.memories_backend.feature.auth.repository.UserRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Uses @SpringBootTest, not @WebMvcTest: the latter loads Boot's default security instead of
 * SecurityConfig, so every assertion here would test the wrong filter chain.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthControllerTest {

	private static final String ALICE = """
			{"email":"alice@example.com","password":"secret12"}""";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void reset() {
		this.userRepository.deleteAll();
	}

	private void registerAlice() throws Exception {
		this.mockMvc.perform(post("/api/register")
				.contentType(MediaType.APPLICATION_JSON).content(ALICE));
	}


	@Test
	void registerIsPublicAndDerivesDisplayNameFromEmail() throws Exception {
		this.mockMvc.perform(post("/api/register")
				.contentType(MediaType.APPLICATION_JSON).content(ALICE))
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.email").value("alice@example.com"))
			.andExpect(jsonPath("$.displayName").value("alice"))
			.andExpect(jsonPath("$.username").doesNotExist())
			.andExpect(jsonPath("$.id").exists())
			.andExpect(jsonPath("$.localCreatedAt").exists())
			.andExpect(jsonPath("$.password").doesNotExist())
			.andExpect(jsonPath("$.passwordHash").doesNotExist())
			.andExpect(jsonPath("$.role").doesNotExist())
			.andExpect(jsonPath("$.serverCreatedAt").doesNotExist());
	}

	@Test
	void registerRejectsInvalidPayloadWith400AndFieldErrors() throws Exception {
		this.mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"nope","password":"short"}"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.email").exists())
			.andExpect(jsonPath("$.fieldErrors.password").exists());
	}

	@ParameterizedTest
	@ValueSource(strings = { "a@b", "x@localhost", "foo@example" })
	void registerRejectsAnEmailWhoseDomainHasNoDot(String email) throws Exception {
		// The built-in @Email check passes all of these; only its regexp rejects them.
		this.mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"secret12\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.email").value("email must be a valid address"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "a@b.co", "first.last+tag@sub.example.co.uk" })
	void registerAcceptsAShortTldAPlusTagAndAMultiLevelDomain(String email) throws Exception {
		this.mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"secret12\"}"))
			.andExpect(status().isCreated());
	}

	@Test
	void registerStillRejectsAMalformedAddressThatTheRegexpAloneWouldAccept() throws Exception {
		// regexp adds to the built-in check rather than replacing it: ".+@.+\..{2,}" matches this.
		this.mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"foo@@example.com","password":"secret12"}"""))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.email").exists());
	}

	@Test
	void registeringSameEmailTwiceReturns409() throws Exception {
		registerAlice();
		this.mockMvc.perform(post("/api/register")
				.contentType(MediaType.APPLICATION_JSON).content(ALICE))
			.andExpect(status().isConflict())
			.andExpect(jsonPath("$.status").value(409));
	}

	@Test
	void registerNormalisesEmailCaseSoTheSameAddressCannotRegisterTwice() throws Exception {
		registerAlice();
		this.mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"ALICE@Example.com","password":"secret12"}"""))
			.andExpect(status().isConflict());
	}


	@Test
	void loginWithoutCredentialsReturnsJson401AndNoBasicChallenge() throws Exception {
		this.mockMvc.perform(post("/api/login"))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(jsonPath("$.status").value(401))
			.andExpect(header().doesNotExist("WWW-Authenticate"));
	}

	@Test
	void loginWithWrongPasswordReturnsJson401AndNoBasicChallenge() throws Exception {
		registerAlice();
		this.mockMvc.perform(post("/api/login")
				.with(httpBasic("alice@example.com", "wrongpass")))
			.andExpect(status().isUnauthorized())
			.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
			.andExpect(header().doesNotExist("WWW-Authenticate"));
	}

	@Test
	void loginWithUnknownEmailReturnsTheSameBodyAsAWrongPassword() throws Exception {
		this.mockMvc.perform(post("/api/login")
				.with(httpBasic("nobody@example.com", "secret12")))
			.andExpect(status().isUnauthorized())
			.andExpect(jsonPath("$.message").value("Authentication required"));
	}

	@Test
	void loginWithEmailAndPasswordReturnsCurrentUserAndCreatesNoSession() throws Exception {
		registerAlice();
		this.mockMvc.perform(post("/api/login")
				.with(httpBasic("alice@example.com", "secret12")))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.email").value("alice@example.com"))
			.andExpect(jsonPath("$.displayName").value("alice"))
			.andExpect(jsonPath("$.passwordHash").doesNotExist())
			// Pins statelessness: fails if a session repository is reintroduced.
			.andExpect(header().doesNotExist("Set-Cookie"));
	}


	@Test
	void logoutReturns204() throws Exception {
		registerAlice();
		this.mockMvc.perform(post("/api/logout")
				.with(httpBasic("alice@example.com", "secret12")))
			.andExpect(status().isNoContent());
	}

	@Test
	void logoutWithoutCredentialsAlsoReturns204() throws Exception {
		this.mockMvc.perform(post("/api/logout")).andExpect(status().isNoContent());
	}


	@Test
	void unknownPathReturns404InTheApiErrorShape() throws Exception {
		registerAlice();
		this.mockMvc.perform(get("/api/nope")
				.with(httpBasic("alice@example.com", "secret12")))
			.andExpect(status().isNotFound())
			.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void wrongHttpMethodReturns405InTheApiErrorShape() throws Exception {
		registerAlice();
		this.mockMvc.perform(get("/api/login")
				.with(httpBasic("alice@example.com", "secret12")))
			.andExpect(status().isMethodNotAllowed())
			.andExpect(jsonPath("$.status").value(405));
	}
}
