package com.example.memories_backend.feature.auth.repository;

import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.memories_backend.feature.auth.entity.User;

/** Emails and usernames are lower-cased before every write and every lookup, so no IgnoreCase. */
public interface UserRepository extends JpaRepository<User, UUID> {

	Optional<User> findByEmail(String email);

	boolean existsByEmail(String email);

	boolean existsByUsername(String username);
}
