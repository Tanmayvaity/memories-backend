package com.example.memories_backend.feature.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.example.memories_backend.feature.tag.repository.TagRepository;
import com.example.memories_backend.feature.user.repository.UserRepository;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class UserControllerTest {

	private static final String EMAIL = "alice@example.com";
	private static final String PASSWORD = "secret12";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private TagRepository tagRepository;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void reset() throws Exception {
		tagRepository.deleteAll();
		userRepository.deleteAll();
		mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + EMAIL + "\",\"password\":\"" + PASSWORD + "\"}"))
			.andExpect(status().isCreated());
	}

	@Test
	void getUserReturnsTheCaller() throws Exception {
		mockMvc.perform(get("/api/me").with(httpBasic(EMAIL, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.id").isNotEmpty())
			.andExpect(jsonPath("$.email").value(EMAIL))
			.andExpect(jsonPath("$.serverCreatedAt").doesNotExist())
			.andExpect(jsonPath("$.role").doesNotExist())
			.andExpect(jsonPath("$.passwordHash").doesNotExist());
	}

	@Test
	void getUserWithoutCredentialsReturns401() throws Exception {
		mockMvc.perform(get("/api/me"))
			.andExpect(status().isUnauthorized());
	}
}
