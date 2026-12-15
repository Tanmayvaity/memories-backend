package com.example.memories_backend.feature.memory.exception;

import java.util.Collection;
import java.util.UUID;

/** A tag id that is unknown or not the caller's. Maps to 400. */
public class InvalidTagIdException extends RuntimeException {

	public InvalidTagIdException(Collection<UUID> ids) {
		super("Invalid tag id: " + ids.stream().map(UUID::toString).sorted().toList());
	}
}
