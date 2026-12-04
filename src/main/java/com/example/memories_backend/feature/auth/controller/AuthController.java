package com.example.memories_backend.feature.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.memories_backend.common.exception.ApiError;
import com.example.memories_backend.feature.auth.config.SecurityConfig;
import com.example.memories_backend.feature.auth.dto.RegisterRequest;
import com.example.memories_backend.feature.auth.dto.UserResponse;
import com.example.memories_backend.feature.auth.security.AppUserDetails;
import com.example.memories_backend.feature.auth.service.AuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/** Auth endpoints. Basic Auth uses the email as the identifier, not the handle. */
@Tag(name = "Auth", description = "Registration, login and logout.")
@RestController
@RequestMapping("/api")
public class AuthController {

	private final AuthService authService;

	AuthController(AuthService authService) {
		this.authService = authService;
	}

	/** Creates an account from email and password. 201; 409 email taken; 400 invalid. */
	@Operation(
	summary = "Create a user account",
	description = "Registers a new account using an email address and password. Returns the created user profile and triggers account verification."
	)
	@ApiResponses({
			@ApiResponse(responseCode = "201", description = "Created",
					content = @Content(schema = @Schema(implementation = UserResponse.class))),
			@ApiResponse(responseCode = "400", description = "Invalid body",
					content = @Content(schema = @Schema(implementation = ApiError.class))),
			@ApiResponse(responseCode = "409", description = "Email taken",
					content = @Content(schema = @Schema(implementation = ApiError.class)))
	})
	@PostMapping("/register")
	public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(this.authService.register(request));
	}

	/** Returns the authenticated user. 200; 401 unauthenticated. */
	@Operation(summary = "Verify credentials and return the caller",
			description = "No token is issued: the client keeps the credentials and sends them "
					+ "on every request.",
			security = @SecurityRequirement(name = SecurityConfig.BASIC_AUTH))
	@ApiResponses({
			@ApiResponse(responseCode = "200", description = "OK",
					content = @Content(schema = @Schema(implementation = UserResponse.class))),
			@ApiResponse(responseCode = "401", description = "Unauthenticated",
					content = @Content(schema = @Schema(implementation = ApiError.class)))
	})
	@PostMapping("/login")
	public ResponseEntity<UserResponse> login(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails principal) {
		return ResponseEntity.ok(UserResponse.from(principal));
	}

	/** No-op: the client deleting its stored credentials is the real logout. 204. */
	@Operation(summary = "Logout",
			description = "Public no-op kept for client symmetry: Basic Auth holds no server "
					+ "state, so a client that already discarded its credentials still gets 204.")
	@ApiResponse(responseCode = "204", description = "No content")
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		SecurityContextHolder.clearContext();
		return ResponseEntity.noContent().build();
	}
}
