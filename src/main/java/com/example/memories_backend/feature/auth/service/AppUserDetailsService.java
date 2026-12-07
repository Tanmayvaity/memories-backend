package com.example.memories_backend.feature.auth.service;

import java.util.Locale;

import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.memories_backend.feature.user.repository.UserRepository;
import com.example.memories_backend.feature.auth.security.AppUserDetails;

@Service
public class AppUserDetailsService implements UserDetailsService {

	private final UserRepository userRepository;

	AppUserDetailsService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	@Override
	@Transactional(readOnly = true)
	public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
		String normalizedEmail = (email == null) ? ""
				: email.trim().toLowerCase(Locale.ROOT);
		return userRepository.findByEmail(normalizedEmail)
			.map(AppUserDetails::new)
			.orElseThrow(() -> new UsernameNotFoundException("Bad credentials"));
	}
}
