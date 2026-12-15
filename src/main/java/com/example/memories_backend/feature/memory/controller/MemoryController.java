package com.example.memories_backend.feature.memory.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.example.memories_backend.feature.auth.config.SecurityConfig;
import com.example.memories_backend.feature.auth.security.AppUserDetails;
import com.example.memories_backend.feature.memory.dto.BatchDeleteMemoriesRequest;
import com.example.memories_backend.feature.memory.dto.CreateMemoryRequest;
import com.example.memories_backend.feature.memory.dto.MemoryFilter;
import com.example.memories_backend.feature.memory.dto.MemoryResponse;
import com.example.memories_backend.feature.memory.dto.MemorySort;
import com.example.memories_backend.feature.memory.dto.UpdateMemoryRequest;
import com.example.memories_backend.feature.memory.service.MemoryService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@Tag(name = "Memories", description = "The caller's memories.")
@SecurityRequirement(name = SecurityConfig.BASIC_AUTH)
@RestController
@RequestMapping("/api/memories")
public class MemoryController {

	private final MemoryService memoryService;

	MemoryController(MemoryService memoryService) {
		this.memoryService = memoryService;
	}

	/** Lists the caller's non-hidden memories, optionally of one date. 200; 400 unknown filter, sortBy or order, or bad date. */
	@Operation(summary = "List memories")
	@GetMapping
	public List<MemoryResponse> getMemories(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@RequestParam(defaultValue = "ALL") MemoryFilter filter,
			@RequestParam(defaultValue = "DATE_ADDED") MemorySort sortBy,
			@RequestParam(defaultValue = "DESC") Sort.Direction order,
			@RequestParam(required = false) LocalDate date) {
		return memoryService.getMemories(user.id(), false, filter, sortBy, order, date);
	}

	/** Lists the caller's hidden memories, optionally of one date. 200; 400 unknown filter, sortBy or order, or bad date. */
	@Operation(summary = "List hidden memories")
	@GetMapping("/hidden")
	public List<MemoryResponse> getHiddenMemories(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@RequestParam(defaultValue = "ALL") MemoryFilter filter,
			@RequestParam(defaultValue = "DATE_ADDED") MemorySort sortBy,
			@RequestParam(defaultValue = "DESC") Sort.Direction order,
			@RequestParam(required = false) LocalDate date) {
		return memoryService.getMemories(user.id(), true, filter, sortBy, order, date);
	}

	/** Lists the caller's non-hidden memories from earlier weeks, months and years of this date. 200; 400 missing or bad date. */
	@Operation(summary = "List on-this-day memories")
	@GetMapping("/on-this-day")
	public List<MemoryResponse> getOnThisDayMemories(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@RequestParam LocalDate date) {
		return memoryService.getOnThisDayMemories(user.id(), date);
	}

	/** 200; 404 not found. */
	@Operation(summary = "Get a memory")
	@GetMapping("/{id}")
	public MemoryResponse getMemory(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@PathVariable UUID id) {
		return memoryService.getMemory(user.id(), id);
	}

	/** Creates a memory with a client id; repeating it is safe. 201; 200 already created; 409 id taken; 400 invalid or bad tag id. */
	@Operation(summary = "Create a memory")
	@PostMapping
	public ResponseEntity<MemoryResponse> create(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@Valid @RequestBody CreateMemoryRequest request) {
		MemoryService.Created created = memoryService.create(user.id(), request);
		return ResponseEntity.status(created.isNew() ? HttpStatus.CREATED : HttpStatus.OK)
			.body(created.memory());
	}

	/** Replaces every editable field and the tag set. 200; 404 not found; 409 stale version; 400 invalid or bad tag id. */
	@Operation(summary = "Update a memory")
	@PutMapping("/{id}")
	public MemoryResponse update(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@PathVariable UUID id, @Valid @RequestBody UpdateMemoryRequest request) {
		return memoryService.update(user.id(), id, request);
	}

	/** 204, whether or not the memory existed. */
	@Operation(summary = "Delete a memory")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@PathVariable UUID id) {
		memoryService.delete(user.id(), id);
		return ResponseEntity.noContent().build();
	}

	/** Deletes up to 100 memories; unknown ids are skipped. 204; 400 invalid. */
	@Operation(summary = "Delete several memories")
	@PostMapping("/delete")
	public ResponseEntity<Void> batchDelete(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@Valid @RequestBody BatchDeleteMemoriesRequest request) {
		memoryService.deleteAll(user.id(), request.ids());
		return ResponseEntity.noContent().build();
	}
}
