package com.example.memories_backend.feature.auth.config;

import java.io.IOException;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.stereotype.Component;

import tools.jackson.databind.json.JsonMapper;

import com.example.memories_backend.common.exception.ApiError;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Writes the 403 body as an ApiError; without it Spring returns 403 with an empty body. */
@Component
public class RestAccessDeniedHandler implements AccessDeniedHandler {

	private static final String MESSAGE = "Access denied";

	private final JsonMapper jsonMapper;

	RestAccessDeniedHandler(JsonMapper jsonMapper) {
		this.jsonMapper = jsonMapper;
	}

	@Override
	public void handle(HttpServletRequest request, HttpServletResponse response,
			AccessDeniedException accessDeniedException) throws IOException {

		response.setStatus(HttpStatus.FORBIDDEN.value());
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
		response.setCharacterEncoding("UTF-8");
		response.getWriter().write(this.jsonMapper.writeValueAsString(
				ApiError.of(HttpStatus.FORBIDDEN.value(), "Forbidden", MESSAGE)));
		response.getWriter().flush();
	}
}
