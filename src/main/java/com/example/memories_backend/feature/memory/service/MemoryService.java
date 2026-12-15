package com.example.memories_backend.feature.memory.service;

import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.memory.dto.CreateMemoryRequest;
import com.example.memories_backend.feature.memory.dto.MemoryFilter;
import com.example.memories_backend.feature.memory.dto.MemoryResponse;
import com.example.memories_backend.feature.memory.dto.MemorySort;
import com.example.memories_backend.feature.memory.dto.UpdateMemoryRequest;
import com.example.memories_backend.feature.memory.entity.Memory;
import com.example.memories_backend.feature.memory.exception.InvalidTagIdException;
import com.example.memories_backend.feature.memory.exception.MemoryConflictException;
import com.example.memories_backend.feature.memory.exception.MemoryNotFoundException;
import com.example.memories_backend.feature.memory.repository.MemoryRepository;
import com.example.memories_backend.feature.tag.entity.Tag;
import com.example.memories_backend.feature.tag.repository.TagRepository;
import com.example.memories_backend.feature.user.repository.UserRepository;

@Service
public class MemoryService {

	private final MemoryRepository memoryRepository;
	private final TagRepository tagRepository;
	private final UserRepository userRepository;

	MemoryService(MemoryRepository memoryRepository, TagRepository tagRepository,
			UserRepository userRepository) {
		this.memoryRepository = memoryRepository;
		this.tagRepository = tagRepository;
		this.userRepository = userRepository;
	}

	/** Returns the caller's hidden or non-hidden memories, filtered, sorted and, if date is set, of that date only. */
	@Transactional(readOnly = true)
	public List<MemoryResponse> getMemories(UUID userId, boolean hidden, MemoryFilter filter,
			MemorySort sortBy, Sort.Direction order, LocalDate date) {
		Sort.Order primary = new Sort.Order(order, sortBy.property());
		Sort sort = Sort.by(sortBy == MemorySort.TITLE ? primary.ignoreCase() : primary,
				new Sort.Order(order, "id")); // id breaks ties, so equal keys keep a stable order
		List<Memory> memories = switch (filter) {
			case ALL -> date == null
					? memoryRepository.findByUserIdAndHidden(userId, hidden, sort)
					: memoryRepository.findByUserIdAndHiddenAndMemoryForTimestamp(userId, hidden, date, sort);
			case FAVOURITE -> date == null
					? memoryRepository.findByUserIdAndHiddenAndFavouriteTrue(userId, hidden, sort)
					: memoryRepository.findByUserIdAndHiddenAndFavouriteTrueAndMemoryForTimestamp(userId, hidden,
							date, sort);
		};
		return memories.stream().map(MemoryResponse::from).toList();
	}

	/** Returns the caller's non-hidden memories from 1, 2, 3 weeks, 1, 2, 3, 6 months and every year
	 * before this date, newest first. */
	@Transactional(readOnly = true)
	public List<MemoryResponse> getOnThisDayMemories(UUID userId, LocalDate date) {
		Optional<LocalDate> earliest = memoryRepository.findEarliestMemoryDate(userId);
		if (earliest.isEmpty()) {
			return List.of();
		}
		List<LocalDate> dates = new ArrayList<>(List.of(date.minusWeeks(1), date.minusWeeks(2),
				date.minusWeeks(3), date.minusMonths(1), date.minusMonths(2), date.minusMonths(3),
				date.minusMonths(6)));
		for (int years = 1; date.getYear() - years >= earliest.get().getYear(); years++) {
			dates.add(date.minusYears(years)); // from date each time, so 29 Feb is not lost after one leap year
		}
		Sort sort = Sort.by(Sort.Direction.DESC, "memoryForTimestamp", "id");
		return memoryRepository.findByUserIdAndHiddenFalseAndMemoryForTimestampIn(userId, dates, sort)
			.stream().map(MemoryResponse::from).toList();
	}

	/** Throws MemoryNotFoundException if it is missing or not the caller's. */
	@Transactional(readOnly = true)
	public MemoryResponse getMemory(UUID userId, UUID id) {
		return memoryRepository.findByIdAndUserId(id, userId)
			.map(MemoryResponse::from)
			.orElseThrow(MemoryNotFoundException::new);
	}

	/** Returns the created memory, or the existing one if this id was already created. */
	@Transactional
	public Created create(UUID userId, CreateMemoryRequest request) {
		Optional<Memory> existing = memoryRepository.findWithTagsById(request.id());
		if (existing.isPresent()) {
			if (!existing.get().getUser().getId().equals(userId)) {
				throw new MemoryConflictException("Memory id is already in use");
			}
			return new Created(MemoryResponse.from(existing.get()), false);
		}

		Set<Tag> tags = loadOwnedTags(userId, request.tagIds());
		Instant localCreatedAt = Objects.requireNonNullElse(request.localCreatedAt(), Instant.now());
		Memory memory = new Memory(request.id(), userRepository.getReferenceById(userId),
				request.title().trim(), request.content(), request.hidden(), request.favourite(),
				request.memoryForTimestamp(), request.latitude(), request.longitude(), localCreatedAt,
				Objects.requireNonNullElse(request.localUpdatedAt(), localCreatedAt), tags);
		try {
			// saveAndFlush, not save: the INSERT must run inside this try to catch the violation.
			return new Created(MemoryResponse.from(memoryRepository.saveAndFlush(memory)), true);
		}
		catch (DataIntegrityViolationException ex) {
			throw new MemoryConflictException("Memory id is already in use");
		}
	}

	/** Returns the updated memory. Throws MemoryConflictException if the version is stale. */
	@Transactional
	public MemoryResponse update(UUID userId, UUID id, UpdateMemoryRequest request) {
		Memory memory = memoryRepository.findByIdAndUserId(id, userId)
			.orElseThrow(MemoryNotFoundException::new);
		if (!memory.getVersion().equals(request.version())) {
			throw new MemoryConflictException("Memory was changed since version " + request.version());
		}

		Set<Tag> tags = loadOwnedTags(userId, request.tagIds());
		memory.setTitle(request.title().trim());
		memory.setContent(request.content());
		memory.setHidden(request.hidden());
		memory.setFavourite(request.favourite());
		memory.setMemoryForTimestamp(request.memoryForTimestamp());
		memory.setLatitude(request.latitude());
		memory.setLongitude(request.longitude());
		memory.setLocalUpdatedAt(Objects.requireNonNullElse(request.localUpdatedAt(), Instant.now()));
		memory.setTags(tags);
		memoryRepository.flush(); // runs the UPDATE now so the response carries the new version
		return MemoryResponse.from(memory);
	}

	/** Deletes the caller's memory and its tag links, if it exists. */
	@Transactional
	public void delete(UUID userId, UUID id) {
		memoryRepository.findByIdAndUserId(id, userId).ifPresent(memoryRepository::delete);
	}

	/** Deletes whichever of the ids are the caller's memories, with their tag links; the rest are skipped. */
	@Transactional
	public void deleteAll(UUID userId, List<UUID> ids) {
		memoryRepository.deleteOwned(userId, ids);
	}

	/** Returns the caller's tags with these ids. Throws InvalidTagIdException if any is missing. */
	private Set<Tag> loadOwnedTags(UUID userId, List<UUID> tagIds) {
		if (tagIds == null || tagIds.isEmpty()) {
			return new HashSet<>();
		}
		Set<UUID> wanted = new HashSet<>(tagIds);
		Set<Tag> tags = new HashSet<>(tagRepository.findByUserIdAndIdIn(userId, wanted));
		if (tags.size() != wanted.size()) {
			Set<UUID> found = tags.stream().map(Tag::getId).collect(Collectors.toSet());
			wanted.removeAll(found);
			throw new InvalidTagIdException(wanted);
		}
		return tags;
	}

	/** The memory, and whether this call created it. */
	public record Created(MemoryResponse memory, boolean isNew) {
	}
}
