package com.example.memories_backend.common.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;

/** Document-level OpenAPI metadata. The auth scheme is declared by SecurityConfig. */
@Configuration
public class OpenApiConfig {

	@Bean
	OpenAPI memoriesOpenApi() {
		return new OpenAPI().info(new Info()
				.title("Memories API")
				.version("v1")
				.description("Docoumentation for the entire Memories app for mobile clients (Android/iOS)"));
	}
}
