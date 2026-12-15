package com.example.memories_backend.feature.memory.dto;

/** Sort key of GET /api/memories. DATE_ADDED is localCreatedAt, MEMORY_DATE is memoryForTimestamp. */
public enum MemorySort {
	DATE_ADDED("localCreatedAt"),
	MEMORY_DATE("memoryForTimestamp"),
	TITLE("title");

	private final String property;

	MemorySort(String property) {
		this.property = property;
	}

	public String property() {
		return property;
	}
}
