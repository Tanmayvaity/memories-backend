package com.example.memories_backend.feature.tag.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.user.repository.UserRepository;
import com.example.memories_backend.feature.tag.dto.CreateTagRequest;
import com.example.memories_backend.feature.tag.dto.TagResponse;
import com.example.memories_backend.feature.tag.dto.UpdateTagRequest;
import com.example.memories_backend.feature.tag.entity.Tag;
import com.example.memories_backend.feature.tag.exception.TagConflictException;
import com.example.memories_backend.feature.tag.exception.TagNotFoundException;
import com.example.memories_backend.feature.tag.repository.TagMemoryCount;
import com.example.memories_backend.feature.tag.repository.TagRepository;

@Service
public class TagService {

	private static final String NAME_TAKEN = "A tag with this name already exists";

	private final TagRepository tagRepository;
	private final UserRepository userRepository;

	TagService(TagRepository tagRepository, UserRepository userRepository) {
		this.tagRepository = tagRepository;
		this.userRepository = userRepository;
	}

	/** Returns the caller's tags, oldest first. */
	@Transactional(readOnly = true)
	public List<TagResponse> getTags(UUID userId) {
		Map<UUID, Long> counts = tagRepository.countMemoriesPerTag(userId).stream()
			.collect(Collectors.toMap(TagMemoryCount::tagId, TagMemoryCount::count));
		return tagRepository.findByUserIdOrderByServerCreatedAt(userId).stream()
			.map(tag -> TagResponse.from(tag, counts.getOrDefault(tag.getId(), 0L)))
			.toList();
	}

	/** Returns the created tag, or the existing one if this id was already created. */
	@Transactional
	public Created create(UUID userId, CreateTagRequest request) {
		Optional<Tag> existing = tagRepository.findById(request.id());
		if (existing.isPresent()) {
			if (!existing.get().getUser().getId().equals(userId)) {
				throw new TagConflictException("Tag id is already in use");
			}
			return new Created(toResponse(existing.get()), false);
		}

		String name = request.name().trim();
		if (tagRepository.existsByUserIdAndNameKey(userId, name.toLowerCase(Locale.ROOT))) {
			throw new TagConflictException(NAME_TAKEN);
		}

		Instant now = Instant.now();
		Instant localCreatedAt = Objects.requireNonNullElse(request.localCreatedAt(), now);
		Tag tag = new Tag(request.id(), userRepository.getReferenceById(userId), name,
				request.color(), localCreatedAt,
				Objects.requireNonNullElse(request.localUpdatedAt(), localCreatedAt));
		try {
			// saveAndFlush, not save: the INSERT must run inside this try to catch the violation.
			return new Created(TagResponse.from(tagRepository.saveAndFlush(tag), 0), true);
		}
		catch (DataIntegrityViolationException ex) {
			throw new TagConflictException(NAME_TAKEN);
		}
	}

	/** Returns the updated tag. Throws TagConflictException if the version is stale. */
	@Transactional
	public TagResponse update(UUID userId, UUID id, UpdateTagRequest request) {
		Tag tag = tagRepository.findByIdAndUserId(id, userId).orElseThrow(TagNotFoundException::new);
		if (!tag.getVersion().equals(request.version())) {
			throw new TagConflictException("Tag was changed since version " + request.version());
		}

		String name = request.name().trim();
		if (tagRepository.existsByUserIdAndNameKeyAndIdNot(userId, name.toLowerCase(Locale.ROOT), id)) {
			throw new TagConflictException(NAME_TAKEN);
		}
		Instant currentUpdateTime = Instant.now();
		tag.update(name, request.color(), Objects.requireNonNullElse(request.localUpdatedAt(),currentUpdateTime));
		try {
			return toResponse(tagRepository.saveAndFlush(tag));
		}
		catch (DataIntegrityViolationException ex) {
			throw new TagConflictException(NAME_TAKEN);
		}
	}

	/** Deletes the caller's tag if it exists. */
	@Transactional
	public void delete(UUID userId, UUID id) {
		deleteAll(userId, List.of(id));
	}

	/** Deletes whichever of the ids are the caller's tags; the rest are skipped. */
	@Transactional
	public void deleteAll(UUID userId, List<UUID> ids) {
		tagRepository.unlinkOwnedFromMemories(userId, ids);
		tagRepository.deleteOwned(userId, ids);
	}

	private TagResponse toResponse(Tag tag) {
		return TagResponse.from(tag, tagRepository.countMemories(tag.getId()));
	}

	/** The tag, and whether this call created it. */
	public record Created(TagResponse tag, boolean isNew) {
	}
}
