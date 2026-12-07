package com.example.memories_backend.feature.tag.dto;

import java.time.OffsetDateTime;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/tags/{id}. {@code version} is the one the client last received. */
public record UpdateTagRequest(
		@NotBlank(message = "name is required")
		@Size(max = 50, message = "name must be at most 50 characters")
		@Schema(example = "Travel")
		String name,
		@Pattern(regexp = "^#[0-9A-Fa-f]{6}$", message = "color must be #RRGGBB")
		@Schema(example = "#FF5733")
		String color,
		OffsetDateTime localUpdatedAt,
		@NotNull(message = "version is required")
		Long version) {
}
