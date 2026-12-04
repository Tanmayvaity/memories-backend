package com.example.memories_backend.feature.auth.service;

import java.util.Locale;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.auth.dto.RegisterRequest;
import com.example.memories_backend.feature.auth.dto.UserResponse;
import com.example.memories_backend.feature.auth.entity.Role;
import com.example.memories_backend.feature.auth.entity.User;
import com.example.memories_backend.feature.auth.exception.DuplicateCredentialException;
import com.example.memories_backend.feature.auth.repository.UserRepository;

/** Account creation. */
@Service
public class AuthService {

	private static final int MAX_DISPLAY_NAME = 100;

	private final UserRepository userRepository;

	private final PasswordEncoder passwordEncoder;

	AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
	}

	/**
	 * Creates an account with a derived display name.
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

	/** Returns the email local-part, truncated to the column length. Not unique. */
	private static String deriveDisplayName(String email) {
		int at = email.indexOf('@');
		String local = (at > 0) ? email.substring(0, at) : email;
		return (local.length() > MAX_DISPLAY_NAME) ? local.substring(0, MAX_DISPLAY_NAME) : local;
	}
}
