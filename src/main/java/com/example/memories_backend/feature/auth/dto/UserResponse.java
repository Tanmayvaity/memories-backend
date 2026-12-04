package com.example.memories_backend.feature.auth.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.example.memories_backend.feature.auth.entity.User;
import com.example.memories_backend.feature.auth.security.AppUserDetails;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * The only shape in which a user is written to the wire: no hash, no role, no server times.
 * Never return User or AppUserDetails from a controller instead; both expose the hash.
 */
public record UserResponse(UUID id, String email,
		@Schema(description = "Reserved; always null") String username,
		String displayName,
		OffsetDateTime localCreatedAt, OffsetDateTime localUpdatedAt) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getUsername(),
				user.getDisplayName(), user.getLocalCreatedAt(), user.getLocalUpdatedAt());
	}

	public static UserResponse from(AppUserDetails principal) {
		return new UserResponse(principal.id(), principal.email(), principal.username(),
				principal.displayName(), principal.localCreatedAt(), principal.localUpdatedAt());
	}
}
