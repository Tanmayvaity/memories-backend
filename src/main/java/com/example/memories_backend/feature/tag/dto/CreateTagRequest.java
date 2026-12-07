package com.example.memories_backend.feature.tag.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of POST /api/tags. Local timestamps default to the server clock when absent. */
public record CreateTagRequest(
		@NotNull(message = "id is required")
		UUID id,
		@NotBlank(message = "name is required")
		@Size(max = 50, message = "name must be at most 50 characters")
		@Schema(example = "Travel")
		String name,
		@Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "color must be #RRGGBB")
		@Schema(example = "#FF5733")
		String color,
		OffsetDateTime localCreatedAt,
		OffsetDateTime localUpdatedAt) {
}
