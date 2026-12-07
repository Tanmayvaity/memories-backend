package com.example.memories_backend.feature.user.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.memories_backend.common.exception.ApiError;
import com.example.memories_backend.feature.auth.config.SecurityConfig;
import com.example.memories_backend.feature.auth.security.AppUserDetails;
import com.example.memories_backend.feature.user.dto.UserResponse;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;

/** The caller's own account. */
@Tag(name = "User", description = "The caller's account.")
@RestController
@RequestMapping("/api/me")
public class UserController {

	/** Returns the caller. 200; 401 unauthenticated. */
	@Operation(summary = "Get the caller's account",
			security = @SecurityRequirement(name = SecurityConfig.BASIC_AUTH))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "OK",
					content = @Content(schema = @Schema(implementation = UserResponse.class))),
			@ApiResponse(responseCode = "401", description = "Unauthenticated",
					content = @Content(schema = @Schema(implementation = ApiError.class)))
	})
	@GetMapping
	public UserResponse getUser(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user) {
		return UserResponse.from(user);
	}
}
