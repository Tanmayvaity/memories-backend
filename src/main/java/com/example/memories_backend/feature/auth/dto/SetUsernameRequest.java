package com.example.memories_backend.feature.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Body of PATCH /api/me/username. Accepted in any case, stored lower-cased. */
public record SetUsernameRequest(

		@NotBlank(message = "username is required")
		@Pattern(regexp = "^[A-Za-z0-9_]{3,30}$",
				message = "username must be 3-30 characters: letters, digits or underscore")
		String username) {
}
