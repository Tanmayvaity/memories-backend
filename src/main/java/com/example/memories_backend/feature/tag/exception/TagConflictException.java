package com.example.memories_backend.feature.tag.exception;

/** Name taken, id owned by someone else, or a stale version. Maps to 409. */
public class TagConflictException extends RuntimeException {

	public TagConflictException(String message) {
		super(message);
	}
}
