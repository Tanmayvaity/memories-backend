package com.example.memories_backend.feature.tag.dto;

import java.util.List;
import java.util.UUID;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of POST /api/tags/batch-delete. */
public record BatchDeleteTagsRequest(
		@NotEmpty(message = "ids is required")
		@Size(max = 100, message = "ids must hold at most 100 entries")
		List<@NotNull(message = "ids must not contain null") UUID> ids) {
}
