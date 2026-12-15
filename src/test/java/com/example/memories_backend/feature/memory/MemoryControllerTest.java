package com.example.memories_backend.feature.memory;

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

import com.example.memories_backend.feature.memory.repository.MemoryRepository;
import com.example.memories_backend.feature.tag.repository.TagRepository;
import com.example.memories_backend.feature.user.repository.UserRepository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MemoryControllerTest {

	private static final String PASSWORD = "secret12";
	private static final String ALICE = "alice@example.com";
	private static final String BOB = "bob@example.com";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private MemoryRepository memoryRepository;

	@Autowired
	private TagRepository tagRepository;

	@Autowired
	private UserRepository userRepository;

	@BeforeEach
	void reset() throws Exception {
		cleanUp();
		userRepository.deleteAll();
		register(ALICE);
		register(BOB);
	}

	// Other test classes delete users and tags; leftover memories would block that through the foreign keys.
	@AfterEach
	void cleanUp() {
		memoryRepository.deleteAll();
		tagRepository.deleteAll();
	}

	private void register(String email) throws Exception {
		mockMvc.perform(post("/api/register").contentType(MediaType.APPLICATION_JSON)
				.content("{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}"))
			.andExpect(status().isCreated());
	}

	private UUID createTag(String email, String name) throws Exception {
		UUID id = UUID.randomUUID();
		mockMvc.perform(post("/api/tags").with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + id + "\",\"name\":\"" + name + "\"}"))
			.andExpect(status().isCreated());
		return id;
	}

	private static String tagIds(UUID... ids) {
		StringBuilder json = new StringBuilder("[");
		for (int i = 0; i < ids.length; i++) {
			json.append(i == 0 ? "" : ",").append('"').append(ids[i]).append('"');
		}
		return json.append(']').toString();
	}

	private ResultActions create(String email, UUID id, String date, boolean hidden, UUID... tags)
			throws Exception {
		return mockMvc.perform(post("/api/memories").with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + id + "\",\"title\":\" Goa trip \",\"content\":\"Beach\","
						+ "\"hidden\":" + hidden + ",\"favourite\":true,\"memoryForTimestamp\":\"" + date
						+ "\",\"latitude\":15.29,\"longitude\":74.12,\"tagIds\":" + tagIds(tags) + "}"));
	}

	private ResultActions update(String email, UUID id, long version, UUID... tags) throws Exception {
		return mockMvc.perform(put("/api/memories/" + id).with(httpBasic(email, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\":\"Goa again\",\"content\":\"Sunset\",\"hidden\":false,"
						+ "\"favourite\":false,\"memoryForTimestamp\":\"2026-01-16\",\"tagIds\":"
						+ tagIds(tags) + ",\"version\":" + version + "}"));
	}

	@Test
	void createReturns201AndRepeatReturnsTheSameMemoryWith200() throws Exception {
		UUID tag = createTag(ALICE, "Travel");
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false, tag)
			.andExpect(status().isCreated())
			.andExpect(jsonPath("$.id").value(id.toString()))
			.andExpect(jsonPath("$.title").value("Goa trip"))
			.andExpect(jsonPath("$.memoryForTimestamp").value("2026-01-15"))
			.andExpect(jsonPath("$.latitude").value(15.29))
			.andExpect(jsonPath("$.favourite").value(true))
			.andExpect(jsonPath("$.tags[0].id").value(tag.toString()))
			.andExpect(jsonPath("$.tags[0].name").value("Travel"))
			.andExpect(jsonPath("$.tags[0].color").doesNotExist())
			.andExpect(jsonPath("$.localCreatedAt").exists())
			.andExpect(jsonPath("$.localUpdatedAt").exists())
			.andExpect(jsonPath("$.version").value(0))
			.andExpect(jsonPath("$.serverCreatedAt").doesNotExist());

		create(ALICE, id, "2026-01-15", false, tag).andExpect(status().isOk());
		assertThat(memoryRepository.count()).isEqualTo(1);
	}

	@Test
	void anotherUsersIdIsAConflict() throws Exception {
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false).andExpect(status().isCreated());
		create(BOB, id, "2026-01-15", false).andExpect(status().isConflict());
	}

	@Test
	void unknownOrOtherUsersTagIdIs400() throws Exception {
		UUID bobsTag = createTag(BOB, "Work");
		UUID unknown = UUID.randomUUID();
		create(ALICE, UUID.randomUUID(), "2026-01-15", false, bobsTag, unknown)
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.message").value(containsString(bobsTag.toString())))
			.andExpect(jsonPath("$.message").value(containsString(unknown.toString())));
		assertThat(memoryRepository.count()).isZero();
	}

	@Test
	void hiddenMemoriesAreOnlyListedByTheHiddenEndpoint() throws Exception {
		UUID visible = UUID.randomUUID();
		UUID hidden = UUID.randomUUID();
		create(ALICE, visible, "2026-01-15", false);
		create(ALICE, hidden, "2026-02-01", true);
		create(BOB, UUID.randomUUID(), "2026-01-15", false);

		mockMvc.perform(get("/api/memories").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(visible.toString()));

		mockMvc.perform(get("/api/memories/" + hidden).with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.hidden").value(true));
		mockMvc.perform(get("/api/memories/hidden?filter=FAVOURITE").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(1))
			.andExpect(jsonPath("$[0].id").value(hidden.toString()));
		mockMvc.perform(get("/api/memories/hidden").with(httpBasic(BOB, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get("/api/memories/" + hidden).with(httpBasic(BOB, PASSWORD)))
			.andExpect(status().isNotFound());
	}

	@Test
	void listFiltersFavouritesAndSorts() throws Exception {
		UUID first = UUID.randomUUID();
		UUID second = UUID.randomUUID();
		create(ALICE, first, "2026-03-01", false);
		create(ALICE, second, "2026-01-01", false);
		mockMvc.perform(post("/api/memories").with(httpBasic(ALICE, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + UUID.randomUUID() + "\",\"title\":\"apples\",\"content\":\"x\","
						+ "\"hidden\":false,\"favourite\":false,\"memoryForTimestamp\":\"2026-02-01\"}"))
			.andExpect(status().isCreated());

		mockMvc.perform(get("/api/memories").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(3));

		mockMvc.perform(get("/api/memories?filter=FAVOURITE&sortBy=MEMORY_DATE&order=ASC")
				.with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value(second.toString()))
			.andExpect(jsonPath("$[1].id").value(first.toString()));

		mockMvc.perform(get("/api/memories?sortBy=TITLE&order=ASC").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$[0].title").value("apples"))
			.andExpect(jsonPath("$[1].title").value("Goa trip"));

		mockMvc.perform(get("/api/memories?sortBy=COLOUR").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void dateKeepsOnlyMemoriesOfThatDate() throws Exception {
		UUID first = UUID.randomUUID();
		UUID second = UUID.randomUUID();
		create(ALICE, first, "2026-12-15", false);
		create(ALICE, second, "2026-12-15", false);
		create(ALICE, UUID.randomUUID(), "2026-12-14", false);
		create(ALICE, UUID.randomUUID(), "2026-12-15", true);
		create(BOB, UUID.randomUUID(), "2026-12-15", false);

		mockMvc.perform(get("/api/memories?date=2026-12-15").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(2));
		mockMvc.perform(get("/api/memories?filter=FAVOURITE&date=2026-12-15").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(2));
		mockMvc.perform(get("/api/memories/hidden?date=2026-12-15").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(1));
		mockMvc.perform(get("/api/memories?date=2026-12-13").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(0));
		mockMvc.perform(get("/api/memories?date=15-12-2026").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isBadRequest());
	}

	@Test
	void onThisDayListsEarlierWeeksMonthsAndYearsOfTheGivenDate() throws Exception {
		UUID weekAgo = UUID.randomUUID();
		UUID sixMonthsAgo = UUID.randomUUID();
		UUID twoYearsAgo = UUID.randomUUID();
		create(ALICE, weekAgo, "2026-12-08", false);
		create(ALICE, sixMonthsAgo, "2026-06-15", false);
		create(ALICE, twoYearsAgo, "2024-12-15", false);
		create(ALICE, UUID.randomUUID(), "2026-12-15", false);
		create(ALICE, UUID.randomUUID(), "2026-12-10", false);
		create(ALICE, UUID.randomUUID(), "2025-12-15", true);
		create(BOB, UUID.randomUUID(), "2025-12-15", false);

		mockMvc.perform(get("/api/memories/on-this-day?date=2026-12-15").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(3))
			.andExpect(jsonPath("$[0].id").value(weekAgo.toString()))
			.andExpect(jsonPath("$[1].id").value(sixMonthsAgo.toString()))
			.andExpect(jsonPath("$[2].id").value(twoYearsAgo.toString()));

		mockMvc.perform(get("/api/memories/on-this-day?date=2026-12-15").with(httpBasic(BOB, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(1));
	}

	@Test
	void onThisDayFromALeapDayMatchesThe28thInOtherYears() throws Exception {
		UUID leap = UUID.randomUUID();
		UUID plain = UUID.randomUUID();
		create(ALICE, leap, "2024-02-29", false);
		create(ALICE, plain, "2023-02-28", false);

		mockMvc.perform(get("/api/memories/on-this-day?date=2028-02-29").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$.length()").value(2))
			.andExpect(jsonPath("$[0].id").value(leap.toString()))
			.andExpect(jsonPath("$[1].id").value(plain.toString()));
	}

	@Test
	void onThisDayNeedsAValidDate() throws Exception {
		mockMvc.perform(get("/api/memories/on-this-day").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/memories/on-this-day?date=15-12-2026").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isBadRequest());
		mockMvc.perform(get("/api/memories/on-this-day?date=2026-12-15").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.length()").value(0));
	}

	@Test
	void updateReplacesTagsAndStaleVersionIs409() throws Exception {
		UUID travel = createTag(ALICE, "Travel");
		UUID beach = createTag(ALICE, "Beach");
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false, travel);

		update(ALICE, id, 0, beach)
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.title").value("Goa again"))
			.andExpect(jsonPath("$.memoryForTimestamp").value("2026-01-16"))
			.andExpect(jsonPath("$.latitude").doesNotExist())
			.andExpect(jsonPath("$.tags.length()").value(1))
			.andExpect(jsonPath("$.tags[0].id").value(beach.toString()))
			.andExpect(jsonPath("$.version").value(1));

		update(ALICE, id, 0).andExpect(status().isConflict());
	}

	@Test
	void updateWithBadTagIdIs400AndMissingMemoryIs404() throws Exception {
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false);
		update(ALICE, id, 0, UUID.randomUUID()).andExpect(status().isBadRequest());
		update(BOB, id, 0).andExpect(status().isNotFound());
		update(ALICE, UUID.randomUUID(), 0).andExpect(status().isNotFound());
	}

	@Test
	void deleteRemovesOnlyTheLinksNotTheTags() throws Exception {
		UUID tag = createTag(ALICE, "Travel");
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false, tag);

		mockMvc.perform(delete("/api/memories/" + id).with(httpBasic(BOB, PASSWORD)))
			.andExpect(status().isNoContent());
		assertThat(memoryRepository.existsById(id)).isTrue();

		for (int i = 0; i < 2; i++) {
			mockMvc.perform(delete("/api/memories/" + id).with(httpBasic(ALICE, PASSWORD)))
				.andExpect(status().isNoContent());
		}
		assertThat(memoryRepository.existsById(id)).isFalse();
		assertThat(tagRepository.existsById(tag)).isTrue();
	}

	@Test
	void batchDeleteSkipsUnknownAndOtherUsersIdsAndKeepsTags() throws Exception {
		UUID tag = createTag(ALICE, "Travel");
		UUID mine = UUID.randomUUID();
		UUID theirs = UUID.randomUUID();
		create(ALICE, mine, "2026-01-15", false, tag);
		create(BOB, theirs, "2026-01-15", false);

		mockMvc.perform(post("/api/memories/delete").with(httpBasic(ALICE, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"ids\":" + tagIds(mine, theirs, UUID.randomUUID()) + "}"))
			.andExpect(status().isNoContent());

		assertThat(memoryRepository.existsById(mine)).isFalse();
		assertThat(memoryRepository.existsById(theirs)).isTrue();
		assertThat(tagRepository.existsById(tag)).isTrue();
	}

	@Test
	void batchDeleteRejectsEmptyOrMoreThan100Ids() throws Exception {
		UUID[] ids = new UUID[101];
		for (int i = 0; i < ids.length; i++) {
			ids[i] = UUID.randomUUID();
		}
		for (String body : new String[] { "{\"ids\":" + tagIds(ids) + "}", "{\"ids\":[]}" }) {
			mockMvc.perform(post("/api/memories/delete").with(httpBasic(ALICE, PASSWORD))
					.contentType(MediaType.APPLICATION_JSON).content(body))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.fieldErrors.ids").exists());
		}
	}

	@Test
	void deletingATagUnlinksItFromItsMemories() throws Exception {
		UUID tag = createTag(ALICE, "Travel");
		UUID id = UUID.randomUUID();
		create(ALICE, id, "2026-01-15", false, tag);

		mockMvc.perform(delete("/api/tags/" + tag).with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isNoContent());
		mockMvc.perform(get("/api/memories/" + id).with(httpBasic(ALICE, PASSWORD)))
			.andExpect(status().isOk())
			.andExpect(jsonPath("$.tags.length()").value(0));
	}

	@Test
	void tagMemoryCountSkipsHiddenMemories() throws Exception {
		UUID tag = createTag(ALICE, "Travel");
		create(ALICE, UUID.randomUUID(), "2026-01-15", false, tag);
		create(ALICE, UUID.randomUUID(), "2026-01-16", false, tag);
		create(ALICE, UUID.randomUUID(), "2026-01-17", true, tag);

		mockMvc.perform(get("/api/tags").with(httpBasic(ALICE, PASSWORD)))
			.andExpect(jsonPath("$[0].memoryCount").value(2));
	}

	@Test
	void invalidInputIs400() throws Exception {
		mockMvc.perform(post("/api/memories").with(httpBasic(ALICE, PASSWORD))
				.contentType(MediaType.APPLICATION_JSON)
				.content("{\"id\":\"" + UUID.randomUUID() + "\",\"title\":\" \",\"content\":\"\","
						+ "\"latitude\":91}"))
			.andExpect(status().isBadRequest())
			.andExpect(jsonPath("$.fieldErrors.title").exists())
			.andExpect(jsonPath("$.fieldErrors.content").exists())
			.andExpect(jsonPath("$.fieldErrors.hidden").exists())
			.andExpect(jsonPath("$.fieldErrors.memoryForTimestamp").exists())
			.andExpect(jsonPath("$.fieldErrors.latitude").exists());
	}

	@Test
	void memoriesNeedAuthentication() throws Exception {
		mockMvc.perform(get("/api/memories")).andExpect(status().isUnauthorized());
	}
}
