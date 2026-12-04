package com.example.memories_backend.feature.auth.service;

import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.auth.repository.UserRepository;
import com.example.memories_backend.feature.auth.security.AppUserDetails;

/** Security's hook into the database: loads an account by its login email. */
// Without this bean Boot autoconfigures an in-memory user and every real login 401s.
@Service
public class AppUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	AppUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/**
	 * Returns the principal for a login email. Runs once per authenticated request.
	 * Throws UsernameNotFoundException with the same message as a bad password.
	 */
	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String loginIdentifier) throws UsernameNotFoundException {
		String email = (loginIdentifier == null) ? ""
				: loginIdentifier.trim().toLowerCase(Locale.ROOT);
		return this.userRepository.findByEmail(email)
			.map(AppUserDetails::new)
			.orElseThrow(() -> new UsernameNotFoundException("Bad credentials"));
	}
}
