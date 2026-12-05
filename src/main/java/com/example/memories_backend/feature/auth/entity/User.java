package com.example.memories_backend.feature.auth.entity;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.UUID;

import org.hibernate.annotations.UuidGenerator;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * A registered account.
 * Table is {@code users}: {@code user} is a reserved word in both PostgreSQL and H2.
 */
@Entity
@Table(name = "users", uniqueConstraints = {
		@UniqueConstraint(name = "uk_users_email", columnNames = "email"),
		@UniqueConstraint(name = "uk_users_username", columnNames = "username")
})
public class User {

	@Id
	@UuidGenerator(style = UuidGenerator.Style.VERSION_7)
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@Column(name = "email", nullable = false, length = 254)
	private String email;

	@Column(name = "username", length = 50)
	private String username;

	@Column(name = "display_name", nullable = false, length = 100)
	private String displayName;

	@Column(name = "password_hash", nullable = false, length = 60)
	private String passwordHash;

	@Enumerated(EnumType.STRING)
	@Column(name = "role", nullable = false, length = 20)
	private Role role = Role.USER;

	@Column(name = "enabled", nullable = false)
	private boolean enabled = true;

	/** Device clock: when the action happened on the phone. Client-supplied, so UNTRUSTED. */
	@Column(name = "local_created_at", nullable = false)
	private OffsetDateTime localCreatedAt;

	/** Device clock, client-supplied, UNTRUSTED. Never sort, paginate or authorize on it. */
	@Column(name = "local_updated_at", nullable = false)
	private OffsetDateTime localUpdatedAt;

	/** Server clock, authoritative. Sync cursors and conflict resolution use these. */
	@Column(name = "server_created_at", nullable = false, updatable = false)
	private Instant serverCreatedAt;

	/** Server clock, authoritative. Set on every write. */
	@Column(name = "server_updated_at", nullable = false)
	private Instant serverUpdatedAt;

	/** Required by JPA. */
	protected User() {
	}

	public User(String email, String displayName, String passwordHash, Role role) {
		this.email = email;
		this.displayName = displayName;
		this.passwordHash = passwordHash;
		this.role = role;
	}

	/** Sets the server timestamps and seeds missing local ones from the server clock. */
	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		serverCreatedAt = now;
		serverUpdatedAt = now;
		if (localCreatedAt == null) {
			localCreatedAt = now.atOffset(ZoneOffset.UTC);
		}
		if (localUpdatedAt == null) {
			localUpdatedAt = localCreatedAt;
		}
	}

	@PreUpdate
	void onUpdate() {
		serverUpdatedAt = Instant.now();
	}

	public UUID getId() {
		return id;
	}

	public String getEmail() {
		return email;
	}

	public String getUsername() {
		return username;
	}

	public String getDisplayName() {
		return displayName;
	}

	public String getPasswordHash() {
		return passwordHash;
	}

	public Role getRole() {
		return role;
	}

	public boolean isEnabled() {
		return enabled;
	}

	public OffsetDateTime getLocalCreatedAt() {
		return localCreatedAt;
	}

	public OffsetDateTime getLocalUpdatedAt() {
		return localUpdatedAt;
	}

	public Instant getServerCreatedAt() {
		return serverCreatedAt;
	}

	public Instant getServerUpdatedAt() {
		return serverUpdatedAt;
	}

	public void setUsername(String username) {
		this.username = username;
	}

	public void setDisplayName(String displayName) {
		this.displayName = displayName;
	}

	public void setPasswordHash(String passwordHash) {
		this.passwordHash = passwordHash;
	}

	public void setRole(Role role) {
		this.role = role;
	}

	public void setEnabled(boolean enabled) {
		this.enabled = enabled;
	}

	public void setLocalUpdatedAt(OffsetDateTime localUpdatedAt) {
		this.localUpdatedAt = localUpdatedAt;
	}

	// No toString(): it would print the password hash.
}
