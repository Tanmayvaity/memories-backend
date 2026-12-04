package com.example.memories_backend.feature.auth.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

/** Stateless HTTP Basic auth: register and logout are public, everything else needs credentials. */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

	@Bean
	SecurityFilterChain apiSecurityFilterChain(HttpSecurity http,
			RestAuthenticationEntryPoint entryPoint,
			RestAccessDeniedHandler accessDeniedHandler) throws Exception {

		return http
			// Without this every POST returns 403 with an empty body.
			.csrf(csrf -> csrf.disable())
			.formLogin(form -> form.disable())
			.logout(logout -> logout.disable())
			.sessionManagement(session -> session
				.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

			.authorizeHttpRequests(auth -> auth
				// Must stay first: ERROR dispatches are authorized too, which turns a 500
				// into a 401.
				.dispatcherTypeMatchers(DispatcherType.ERROR, DispatcherType.ASYNC).permitAll()
				.requestMatchers("/error").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/register").permitAll()
				.requestMatchers(HttpMethod.POST, "/api/logout").permitAll()

				// Social endpoints go here as they are built, gated on a claimed handle:
				// .requestMatchers("/api/memories/*/share")
				//     .hasAuthority(AppUserDetails.SOCIAL_AUTHORITY)

				.anyRequest().authenticated())

			// Both are needed: httpBasic handles a bad password, exceptionHandling handles
			// a missing Authorization header.
			.httpBasic(basic -> basic.authenticationEntryPoint(entryPoint))
			.exceptionHandling(ex -> ex
				.authenticationEntryPoint(entryPoint)
				.accessDeniedHandler(accessDeniedHandler))

			.build();
	}

	/** Strength 10: under stateless Basic auth this cost is paid on every request. */
	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
