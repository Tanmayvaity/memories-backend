package com.example.memories_backend.feature.tag.exception;

/** No such tag for the caller. Maps to 404. */
public class TagNotFoundException extends RuntimeException {

	public TagNotFoundException() {
		super("Tag not found");
	}
}
