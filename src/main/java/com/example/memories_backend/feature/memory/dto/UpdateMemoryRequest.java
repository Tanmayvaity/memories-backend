package com.example.memories_backend.feature.memory.dto;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Body of PUT /api/memories/{id}. {@code tagIds} replaces the whole set. */
public record UpdateMemoryRequest(
		@NotBlank(message = "title is required")
		@Size(max = 200, message = "title must be at most 200 characters")
		@Schema(example = "Goa trip")
		String title,
		@NotBlank(message = "content is required")
		@Schema(example = "First day at the beach")
		String content,
		@NotNull(message = "hidden is required")
		Boolean hidden,
		@NotNull(message = "favourite is required")
		Boolean favourite,
		@NotNull(message = "memoryForTimestamp is required")
		@Schema(example = "2026-01-15")
		LocalDate memoryForTimestamp,
		@DecimalMin(value = "-90", message = "latitude must be between -90 and 90")
		@DecimalMax(value = "90", message = "latitude must be between -90 and 90")
		Double latitude,
		@DecimalMin(value = "-180", message = "longitude must be between -180 and 180")
		@DecimalMax(value = "180", message = "longitude must be between -180 and 180")
		Double longitude,
		Instant localUpdatedAt,
		List<@NotNull(message = "tagIds must not contain null") UUID> tagIds,
		@NotNull(message = "version is required")
		Long version) {
}
