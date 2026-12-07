package com.example.memories_backend.feature.auth.config;

import java.io.IOException;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import com.example.memories_backend.common.exception.ApiError;
import com.example.memories_backend.common.exception.DatabaseUnavailable;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Writes the 401 body as an ApiError, with no WWW-Authenticate header; 503 if the database is down. */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private static final Logger logger = LoggerFactory.getLogger(RestAuthenticationEntryPoint.class);

	private static final String MESSAGE = "Authentication required";

	private final JsonMapper jsonMapper;

	RestAuthenticationEntryPoint(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authenticationException) throws IOException {

		// Security wraps a failed user lookup in this; without the check a DB outage reads as 401.
		if (authenticationException instanceof InternalAuthenticationServiceException
				&& DatabaseUnavailable.isCause(authenticationException.getCause())) {
			logger.error("Database unavailable during authentication", authenticationException);
			write(response, DatabaseUnavailable.ERROR);
			return;
		}
		write(response, ApiError.of(HttpStatus.UNAUTHORIZED.value(), "Unauthorized", MESSAGE));
	}

	private void write(HttpServletResponse response, ApiError error) throws IOException {
		response.setStatus(error.status());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(jsonMapper.writeValueAsString(error));
		response.getWriter().flush();
	}
}
