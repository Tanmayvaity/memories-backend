package com.example.memories_backend.feature.auth;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.CannotCreateTransactionException;

import com.example.memories_backend.feature.user.repository.UserRepository;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DatabaseUnavailableTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private UserRepository userRepository;

	@BeforeEach
	void databaseDown() {
		CannotCreateTransactionException down = new CannotCreateTransactionException("down");
		when(userRepository.findByEmail(anyString())).thenThrow(down);
		when(userRepository.existsByEmail(anyString())).thenThrow(down);
		when(userRepository.saveAndFlush(any())).thenThrow(down);
	}

	@Test
	void registerReturns503() throws Exception {
		mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email":"alice@example.com","password":"secret12"}"""))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.status").value(503))
			.andExpect(jsonPath("$.message").value("Service temporarily unavailable"));
	}

	@Test
	void loginReturns503NotUnauthorized() throws Exception {
		mockMvc.perform(post("/api/login").with(httpBasic("alice@example.com", "secret12")))
			.andExpect(status().isServiceUnavailable())
			.andExpect(jsonPath("$.status").value(503));
	}
}
