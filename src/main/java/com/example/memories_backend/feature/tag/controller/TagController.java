package com.example.memories_backend.feature.tag.controller;

import java.util.List;
import java.util.UUID;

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
import org.springframework.web.bind.annotation.RestController;

import com.example.memories_backend.feature.auth.config.SecurityConfig;
import com.example.memories_backend.feature.auth.security.AppUserDetails;
import com.example.memories_backend.feature.tag.dto.BatchDeleteTagsRequest;
import com.example.memories_backend.feature.tag.dto.CreateTagRequest;
import com.example.memories_backend.feature.tag.dto.TagResponse;
import com.example.memories_backend.feature.tag.dto.UpdateTagRequest;
import com.example.memories_backend.feature.tag.service.TagService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;

@io.swagger.v3.oas.annotations.tags.Tag(name = "Tags", description = "The caller's tags.")
@SecurityRequirement(name = SecurityConfig.BASIC_AUTH)
@RestController
@RequestMapping("/api/tags")
public class TagController {

	private final TagService tagService;

	TagController(TagService tagService) {
		this.tagService = tagService;
	}

	/** Lists the caller's tags. 200. */
	@Operation(summary = "List tags")
	@GetMapping
	public List<TagResponse> getTags(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user) {
		return tagService.getTags(user.id());
	}

	/** Creates a tag with a client id; repeating it is safe. 201; 200 already created; 409 name or id taken; 400 invalid. */
	@Operation(summary = "Create a tag")
	@PostMapping
	public ResponseEntity<TagResponse> create(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@Valid @RequestBody CreateTagRequest request) {
		TagService.Created created = tagService.create(user.id(), request);
		return ResponseEntity.status(created.isNew() ? HttpStatus.CREATED : HttpStatus.OK)
			.body(created.tag());
	}

	/** Replaces name and color. 200; 404 not found; 409 stale version or name taken; 400 invalid. */
	@Operation(summary = "Update a tag")
	@PutMapping("/{id}")
	public TagResponse update(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@PathVariable UUID id, @Valid @RequestBody UpdateTagRequest request) {
		return tagService.update(user.id(), id, request);
	}

	/** 204, whether or not the tag existed. */
	@Operation(summary = "Delete a tag")
	@DeleteMapping("/{id}")
	public ResponseEntity<Void> delete(@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@PathVariable UUID id) {
		tagService.delete(user.id(), id);
		return ResponseEntity.noContent().build();
	}

	/** Deletes up to 100 tags; unknown ids are skipped. 204; 400 invalid. */
	@Operation(summary = "Delete several tags")
	@PostMapping("/batch-delete")
	public ResponseEntity<Void> batchDelete(
			@Parameter(hidden = true) @AuthenticationPrincipal AppUserDetails user,
			@Valid @RequestBody BatchDeleteTagsRequest request) {
		tagService.deleteAll(user.id(), request.ids());
		return ResponseEntity.noContent().build();
	}
}
