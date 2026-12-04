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

import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import jakarta.servlet.DispatcherType;

/** Stateless HTTP Basic auth: register and logout are public, everything else needs credentials. */
@Configuration
@EnableWebSecurity
@SecurityScheme(
	name = SecurityConfig.BASIC_AUTH,
	type = SecuritySchemeType.HTTP,
	scheme = "basic",
	description = "Authentication is handled using HTTP Basic Authentication, with users providing their email address and password to authenticate.")
public class SecurityConfig {

	/** Names the scheme in the OpenAPI document. @SecurityRequirement needs a constant. */
	public static final String BASIC_AUTH = "basicAuth";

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

				// The API docs are open; gate or drop springdoc before this is public.
				// .yaml is a suffix, not a segment, so /v3/api-docs/** does not cover it.
				.requestMatchers("/v3/api-docs", "/v3/api-docs.yaml", "/v3/api-docs/**",
					"/swagger-ui.html", "/swagger-ui/**").permitAll()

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
