package com.example.memories_backend.feature.tag;

import java.util.UUID;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.example.memories_backend.feature.tag.repository.TagRepository;
import com.example.memories_backend.feature.user.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TagControllerTest {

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
		register("alice@example.com");
		register("bob@example.com");
	}

	// Other test classes delete users; leftover tags would block that through the foreign key.
	@AfterEach
	void removeTags() {
		tagRepository.deleteAll();
	}

	private void register(String email) throws Exception {
		mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
			.andExpect(status().isCreated());
	}

	private ResultActions create(String email, UUID id, String name) throws Exception {
		return mockMvc.perform(post("/api/tags").with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + id + "\",\"name\":\"" + name + "\",\"color\":\"#FF5733\"}"));
	}

	private ResultActions update(String email, UUID id, String name, long version) throws Exception {
		return mockMvc.perform(put("/api/tags/" + id).with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"name\":\"" + name + "\",\"color\":\"#00FF00\",\"version\":" + version + "}"));
	}

	@Test
	void createReturns201AndRepeatReturnsTheSameTagWith200() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, " Travel ")
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(id.toString()))
			.andExpect(jsonPath("$.name").value("Travel"))
			.andExpect(jsonPath("$.color").value("#FF5733"))
			.andExpect(jsonPath("$.version").value(0))
			.andExpect(jsonPath("$.localCreatedAt").exists())
			.andExpect(jsonPath("$.serverCreatedAt").doesNotExist())
			.andExpect(jsonPath("$.serverUpdatedAt").doesNotExist());

		create("alice@example.com", id, "Travel").andExpect(status().isOk());
		assertThat(tagRepository.count()).isEqualTo(1);
	}

	@Test
	void nameIsUniquePerUserIgnoringCase() throws Exception {
		create("alice@example.com", UUID.randomUUID(), "Travel").andExpect(status().isCreated());
		create("alice@example.com", UUID.randomUUID(), "tRAVEL").andExpect(status().isConflict());
		create("bob@example.com", UUID.randomUUID(), "Travel").andExpect(status().isCreated());
	}

	@Test
	void anotherUsersIdIsAConflict() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, "Travel").andExpect(status().isCreated());
		create("bob@example.com", id, "Work").andExpect(status().isConflict());
	}

	@Test
	void listReturnsOnlyTheCallersTags() throws Exception {
		create("alice@example.com", UUID.randomUUID(), "Travel");
		create("bob@example.com", UUID.randomUUID(), "Work");
		mockMvc.perform(get("/api/tags").with(httpBasic("alice@example.com", PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].name").value("Travel"));
	}

	@Test
	void updateWithCurrentVersionSucceedsAndStaleVersionIs409() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, "Travel");

		update("alice@example.com", id, "Trips", 0)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.name").value("Trips"))
			.andExpect(jsonPath("$.color").value("#00FF00"))
			.andExpect(jsonPath("$.version").value(1));

		update("alice@example.com", id, "Holidays", 0).andExpect(status().isConflict());
	}

	@Test
	void updateToAnotherTagsNameIs409() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, "Travel");
		create("alice@example.com", UUID.randomUUID(), "Work");
		update("alice@example.com", id, "WORK", 0).andExpect(status().isConflict());
		update("alice@example.com", id, "TRAVEL", 0).andExpect(status().isOk());
	}

	@Test
	void anotherUsersTagIsNotFound() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, "Travel");
		update("bob@example.com", id, "Mine", 0).andExpect(status().isNotFound());
		mockMvc.perform(delete("/api/tags/" + id).with(httpBasic("bob@example.com", PASSWORD)))
			.andExpect(status().isNoContent());
		assertThat(tagRepository.existsById(id)).isTrue();
	}

	@Test
	void deleteIsIdempotent() throws Exception {
		UUID id = UUID.randomUUID();
		create("alice@example.com", id, "Travel");
		for (int i = 0; i < 2; i++) {
			mockMvc.perform(delete("/api/tags/" + id).with(httpBasic("alice@example.com", PASSWORD)))
				.andExpect(status().isNoContent());
		}
		assertThat(tagRepository.existsById(id)).isFalse();
	}

	@Test
	void batchDeleteSkipsUnknownAndOtherUsersIds() throws Exception {
		UUID mine = UUID.randomUUID();
		UUID theirs = UUID.randomUUID();
		create("alice@example.com", mine, "Travel");
		create("bob@example.com", theirs, "Work");

		mockMvc.perform(post("/api/tags/batch-delete").with(httpBasic("alice@example.com", PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ids\":[\"" + mine + "\",\"" + theirs + "\",\"" + UUID.randomUUID() + "\"]}"))
			.andExpect(status().isNoContent());

		assertThat(tagRepository.existsById(mine)).isFalse();
		assertThat(tagRepository.existsById(theirs)).isTrue();
	}

	@Test
	void batchDeleteRejectsMoreThan100Ids() throws Exception {
		StringBuilder ids = new StringBuilder();
		for (int i = 0; i < 101; i++) {
			ids.append(i == 0 ? "" : ",").append('"').append(UUID.randomUUID()).append('"');
		}
		mockMvc.perform(post("/api/tags/batch-delete").with(httpBasic("alice@example.com", PASSWORD))
				.contentType(MediaType.APPLICATION_JSON).content("{\"ids\":[" + ids + "]}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.ids").exists());
	}

	@Test
	void invalidInputIs400() throws Exception {
		mockMvc.perform(post("/api/tags").with(httpBasic("alice@example.com", PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + UUID.randomUUID() + "\",\"name\":\"\",\"color\":\"red\"}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.name").exists())
			.andExpect(jsonPath("$.fieldErrors.color").exists());

		mockMvc.perform(delete("/api/tags/not-a-uuid").with(httpBasic("alice@example.com", PASSWORD)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void tagsNeedAuthentication() throws Exception {
		mockMvc.perform(get("/api/tags")).andExpect(status().isUnauthorized());
	}
}
