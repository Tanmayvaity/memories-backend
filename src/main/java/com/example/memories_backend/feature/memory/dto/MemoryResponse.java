package com.example.memories_backend.feature.memory.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

import com.example.memories_backend.feature.memory.entity.Memory;

/** A memory as the client sees it. Send {@code version} back on update. */
public record MemoryResponse(UUID id, String title, String content, boolean hidden, boolean favourite,
		LocalDate memoryForTimestamp, Double latitude, Double longitude, Instant localCreatedAt,
		Instant localUpdatedAt, List<MemoryTag> tags, long version) {

	public record MemoryTag(UUID id, String name) {
	}

	public static MemoryResponse from(Memory memory) {
		List<MemoryTag> tags = memory.getTags().stream()
			.map(tag -> new MemoryTag(tag.getId(), tag.getName()))
			.sorted(Comparator.comparing(MemoryTag::name, String.CASE_INSENSITIVE_ORDER))
			.toList();
		return new MemoryResponse(memory.getId(), memory.getTitle(), memory.getContent(),
				memory.isHidden(), memory.isFavourite(), memory.getMemoryForTimestamp(),
				memory.getLatitude(), memory.getLongitude(), memory.getLocalCreatedAt(),
				memory.getLocalUpdatedAt(), tags, memory.getVersion());
	}
}
