package com.example.memories_backend.common.exception;

import java.time.Instant;
import java.util.Map;

/** The single error shape for the whole API, so a client needs only one error parser. */
public record ApiError(int status, String error, String message, Map<String, String> fieldErrors,
		Instant timestamp) {

	public static ApiError of(int status, String error, String message) {
		return new ApiError(status, error, message, Map.of(), Instant.now());
	}
}
