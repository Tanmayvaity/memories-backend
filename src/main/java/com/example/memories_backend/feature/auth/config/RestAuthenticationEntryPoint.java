package com.example.memories_backend.feature.auth.config;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import com.example.memories_backend.common.exception.ApiError;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Writes the 401 body as an ApiError.
 * Sends no WWW-Authenticate header, so no native credential dialog, and no sendError, so no HTML.
 */
@Component
public class RestAuthenticationEntryPoint implements AuthenticationEntryPoint {

	private static final String MESSAGE = "Authentication required";

	private final JsonMapper jsonMapper;

	RestAuthenticationEntryPoint(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void commence(HttpServletRequest request, HttpServletResponse response,
			AuthenticationException authenticationException) throws IOException {

		response.setStatus(HttpStatus.UNAUTHORIZED.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		// Constant message, never the exception's: that would separate unknown account
		// from wrong password.
		response.getWriter().write(this.jsonMapper.writeValueAsString(
				ApiError.of(HttpStatus.UNAUTHORIZED.value(), "Unauthorized", MESSAGE)));
		response.getWriter().flush();
	}
}
