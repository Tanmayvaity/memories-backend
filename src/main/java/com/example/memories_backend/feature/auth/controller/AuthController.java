package com.example.memories_backend.feature.auth.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.memories_backend.feature.auth.dto.RegisterRequest;
import com.example.memories_backend.feature.auth.dto.SetUsernameRequest;
import com.example.memories_backend.feature.auth.dto.UserResponse;
import com.example.memories_backend.feature.auth.security.AppUserDetails;
import com.example.memories_backend.feature.auth.service.AuthService;

import jakarta.validation.Valid;

/** Auth endpoints. Basic Auth uses the email as the identifier, not the handle. */
@RestController
@RequestMapping("/api")
public class AuthController {

	private final AuthService authService;

	AuthController(AuthService authService) {
		this.authService = authService;
	}

	/** Creates an account from email and password. 201; 409 email taken; 400 invalid. */
	@PostMapping("/register")
	public ResponseEntity<UserResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(this.authService.register(request));
	}

	/** Returns the authenticated user. 200; 401 unauthenticated. */
	@PostMapping("/login")
	public ResponseEntity<UserResponse> login(@AuthenticationPrincipal AppUserDetails principal) {
		return ResponseEntity.ok(UserResponse.from(principal));
	}

	/** Claims the caller's handle, once. 200; 409 taken or already set; 400 invalid. */
	@PatchMapping("/me/username")
	public ResponseEntity<UserResponse> setUsername(
			@AuthenticationPrincipal AppUserDetails principal,
			@Valid @RequestBody SetUsernameRequest request) {
		return ResponseEntity.ok(this.authService.setUsername(principal.id(), request));
	}

	/**
	 * No-op: Basic Auth keeps no server state, so the client deleting its credentials is
	 * the real logout. Public, so a client that already discarded them still gets 204.
	 */
	@PostMapping("/logout")
	public ResponseEntity<Void> logout() {
		SecurityContextHolder.clearContext();
		return ResponseEntity.noContent().build();
	}
}
