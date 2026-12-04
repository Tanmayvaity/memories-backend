package com.example.memories_backend.feature.auth.service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.auth.dto.RegisterRequest;
import com.example.memories_backend.feature.auth.dto.SetUsernameRequest;
import com.example.memories_backend.feature.auth.dto.UserResponse;
import com.example.memories_backend.feature.auth.entity.Role;
import com.example.memories_backend.feature.auth.entity.User;
import com.example.memories_backend.feature.auth.exception.DuplicateCredentialException;
import com.example.memories_backend.feature.auth.repository.UserRepository;

/** Account creation and handle claiming. */
@Service
public class AuthService {

	private static final int MAX_DISPLAY_NAME = 100;

	private static final String USERNAME_UNAVAILABLE = "Username is not available";

	/** Handles a client must never claim: they collide with route segments or invite phishing. */
	private static final Set<String> RESERVED_USERNAMES = Set.of(
			"me", "admin", "administrator", "root", "system", "support", "help",
			"api", "auth", "login", "register", "logout", "user", "users",
			"memories", "settings", "about", "privacy", "terms", "null", "undefined");

	private final UserRepository userRepository;

	private final PasswordEncoder passwordEncoder;

	AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Creates an account with a derived display name and no handle.
	 * Returns the new user; throws DuplicateCredentialException if the email is registered.
	 */
	@Transactional
	public UserResponse register(RegisterRequest request) {
		// Locale.ROOT: under a Turkish locale "I".toLowerCase() is not "i".
		String email = request.email().trim().toLowerCase(Locale.ROOT);

		// Friendly path only. The unique constraint below is the real guard.
		if (this.userRepository.existsByEmail(email)) {
			throw new DuplicateCredentialException("Email is already registered");
		}

		User user = new User(email, deriveDisplayName(email),
				this.passwordEncoder.encode(request.password()), Role.USER);

		try {
			// saveAndFlush, not save: save defers the INSERT past this handler, making the
			// constraint violation uncatchable.
			return UserResponse.from(this.userRepository.saveAndFlush(user));
		}
		catch (DataIntegrityViolationException ex) {
			throw new DuplicateCredentialException("Email is already registered");
		}
	}

	/**
	 * Claims the caller's handle, once.
	 * Returns the updated user; throws DuplicateCredentialException if taken, reserved or set.
	 */
	@Transactional
	public UserResponse setUsername(UUID userId, SetUsernameRequest request) {
		String username = request.username().trim().toLowerCase(Locale.ROOT);

		// Same status and message as "taken", so a probe cannot spot a reserved name.
		if (RESERVED_USERNAMES.contains(username)) {
			throw new DuplicateCredentialException(USERNAME_UNAVAILABLE);
		}

		User user = this.userRepository.findById(userId)
			.orElseThrow(() -> new IllegalStateException("Authenticated user no longer exists"));

		// Read-modify-write: one user racing themselves gets last-write-wins. Accepted.
		if (user.getUsername() != null) {
			throw new DuplicateCredentialException("Username is already set");
		}

		if (this.userRepository.existsByUsername(username)) {
			throw new DuplicateCredentialException(USERNAME_UNAVAILABLE);
		}

		user.setUsername(username);
		user.setLocalUpdatedAt(Instant.now().atOffset(ZoneOffset.UTC));

		try {
			return UserResponse.from(this.userRepository.saveAndFlush(user));
		}
		catch (DataIntegrityViolationException ex) {
			throw new DuplicateCredentialException(USERNAME_UNAVAILABLE);
		}
	}

	/** Returns the email local-part, truncated to the column length. Not unique. */
	private static String deriveDisplayName(String email) {
		int at = email.indexOf('@');
		String local = (at > 0) ? email.substring(0, at) : email;
		return (local.length() > MAX_DISPLAY_NAME) ? local.substring(0, MAX_DISPLAY_NAME) : local;
	}
}
