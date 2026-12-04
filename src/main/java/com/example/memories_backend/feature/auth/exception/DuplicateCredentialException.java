package com.example.memories_backend.feature.auth.exception;

/** A unique field is already in use. Maps to 409. */
public class DuplicateCredentialException extends RuntimeException {

	public DuplicateCredentialException(String message) {
		super(message);
	}
}
