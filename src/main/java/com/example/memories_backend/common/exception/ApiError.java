package com.example.memories_backend.common.exception;

import java.util.Map;

/** The error body for every non-2xx response. */
public record ApiError(int status, String error, String message, Map<String, String> fieldErrors) {

	public static ApiError of(int status, String error, String message) {
		return new ApiError(status, error, message, Map.of());
	}
}
