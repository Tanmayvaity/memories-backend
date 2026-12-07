package com.example.memories_backend.feature.user.dto;

import java.util.UUID;

import com.example.memories_backend.feature.user.entity.User;
import com.example.memories_backend.feature.auth.security.AppUserDetails;

import io.swagger.v3.oas.annotations.media.Schema;

/** The caller-safe view of a user, returned by register, login and GET /api/me. */
public record UserResponse(UUID id, String email,
		@Schema(description = "Reserved; always null") String username,
		String displayName) {

	public static UserResponse from(User user) {
		return new UserResponse(user.getId(), user.getEmail(), user.getUsername(),
				user.getDisplayName());
	}

	public static UserResponse from(AppUserDetails userDetails) {
		return new UserResponse(userDetails.id(), userDetails.email(), userDetails.username(),
				userDetails.displayName());
	}
}
