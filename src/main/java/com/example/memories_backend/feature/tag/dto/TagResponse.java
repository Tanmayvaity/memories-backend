package com.example.memories_backend.feature.tag.dto;

import java.time.Instant;
import java.util.UUID;

import com.example.memories_backend.feature.tag.entity.Tag;

/** A tag as the client sees it; memoryCount excludes hidden memories. Send {@code version} back on update. */
public record TagResponse(UUID id, String name, String color, Instant localCreatedAt,
		Instant localUpdatedAt, long memoryCount, long version) {

	public static TagResponse from(Tag tag, long memoryCount) {
		return new TagResponse(tag.getId(), tag.getName(), tag.getColor(), tag.getLocalCreatedAt(),
				tag.getLocalUpdatedAt(), memoryCount, tag.getVersion());
	}
}
