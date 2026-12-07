package com.example.memories_backend.feature.tag.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.example.memories_backend.feature.tag.entity.Tag;

/** A tag as the client sees it. Send {@code version} back on update. */
public record TagResponse(UUID id, String name, String color, OffsetDateTime localCreatedAt,
		OffsetDateTime localUpdatedAt, long version) {

	public static TagResponse from(Tag tag) {
		return new TagResponse(tag.getId(), tag.getName(), tag.getColor(), tag.getLocalCreatedAt(),
				tag.getLocalUpdatedAt(), tag.getVersion());
	}
}
