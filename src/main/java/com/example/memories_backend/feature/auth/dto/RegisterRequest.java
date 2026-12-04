package com.example.memories_backend.feature.auth.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Registration body. Display name is derived server-side; the handle is claimed later. */
public record RegisterRequest(

		@NotBlank(message = "email is required")
		@Email(message = "email must be a valid address")
		@Size(max = 254, message = "email must be at most 254 characters")
		@Schema(example = "ana@example.com")
		String email,

		// 72 is BCrypt's limit, and it counts bytes while Size counts characters.
		@NotBlank(message = "password is required")
		@Size(min = 8, max = 72, message = "password must be 8-72 characters")
		@Schema(format = "password", example = "hunter2hunter2")
		String password) {

	/** Masks the password; the generated toString would print it. */
	@Override
	public String toString() {
		return "RegisterRequest[email=" + this.email + ", password=***]";
	}
}
