package com.example.memories_backend.feature.auth.dto;

import java.time.OffsetDateTime;
import java.util.UUID;

import com.example.memories_backend.feature.auth.entity.User;
import com.example.memories_backend.feature.auth.security.AppUserDetails;

import io.swagger.v3.oas.annotations.media.Schema;

/** The caller-safe view of a user, returned by register and login. */
public record UserResponse(UUID id, String email,
		@Schema(description = "Reserved; always null") String username,
		String displayName,
		OffsetDateTime localCreatedAt, OffsetDateTime localUpdatedAt) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getUsername(),
				user.getDisplayName(), user.getLocalCreatedAt(), user.getLocalUpdatedAt());
	}

	public static UserResponse from(AppUserDetails userDetails) {
		return new UserResponse(userDetails.id(), userDetails.email(), userDetails.username(),
				userDetails.displayName(), userDetails.localCreatedAt(), userDetails.localUpdatedAt());
	}
}
