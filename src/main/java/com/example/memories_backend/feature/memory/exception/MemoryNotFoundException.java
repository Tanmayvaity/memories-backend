package com.example.memories_backend.feature.memory.exception;

/** No such memory for the caller. Maps to 404. */
public class MemoryNotFoundException extends RuntimeException {

	public MemoryNotFoundException() {
		super("Memory not found");
	}
}
