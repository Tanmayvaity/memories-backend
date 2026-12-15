package com.example.memories_backend.feature.memory.exception;

/** Id owned by someone else, or a stale version. Maps to 409. */
public class MemoryConflictException extends RuntimeException {

	public MemoryConflictException(String message) {
		super(message);
	}
}
