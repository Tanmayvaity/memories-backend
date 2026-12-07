package com.example.memories_backend.feature.tag.entity;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.Locale;
import java.util.UUID;

import com.example.memories_backend.feature.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.persistence.Version;

@Entity
@Table(name = "tags", uniqueConstraints =
		@UniqueConstraint(name = "uk_tags_user_name_key", columnNames = {"user_id", "name_key"}))
public class Tag {

	// Client-generated, so a retried create finds the same row.
	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private User user;

	@Column(name = "name", nullable = false, length = 50)
	private String name;

	// Lower-cased name; the unique constraint on it makes names case-insensitively unique.
	@Column(name = "name_key", nullable = false, length = 50)
	private String nameKey;

	@Column(name = "color", length = 7)
	private String color;

	/** Device clock, client-supplied, UNTRUSTED. */
	@Column(name = "local_created_at", nullable = false)
	private OffsetDateTime localCreatedAt;

	/** Device clock, client-supplied, UNTRUSTED. */
	@Column(name = "local_updated_at", nullable = false)
	private OffsetDateTime localUpdatedAt;

	/** Server clock, authoritative. */
	@Column(name = "server_created_at", nullable = false, updatable = false)
	private Instant serverCreatedAt;

	/** Server clock, authoritative. Set on every write. */
	@Column(name = "server_updated_at", nullable = false)
	private Instant serverUpdatedAt;

	// Null marks a new entity for save(); must stay a wrapper type.
	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	/** Required by JPA. */
	protected Tag() {
	}

	public Tag(UUID id, User user, String name, String color, OffsetDateTime localCreatedAt,
			OffsetDateTime localUpdatedAt) {
		this.id = id;
		this.user = user;
		rename(name);
		this.color = color;
		this.localCreatedAt = localCreatedAt;
		this.localUpdatedAt = localUpdatedAt;
	}

	@PrePersist
	void onCreate() {
		Instant now = Instant.now();
		serverCreatedAt = now;
		serverUpdatedAt = now;
	}

	@PreUpdate
	void onUpdate() {
		serverUpdatedAt = Instant.now();
	}

	/** Replaces the editable fields. */
	public void update(String name, String color, OffsetDateTime localUpdatedAt) {
		rename(name);
		this.color = color;
		this.localUpdatedAt = localUpdatedAt;
	}

	private void rename(String name) {
		this.name = name;
		// Locale.ROOT: under a Turkish locale "I".toLowerCase() is not "i".
		nameKey = name.toLowerCase(Locale.ROOT);
	}

	public UUID getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getName() {
		return name;
	}

	public String getNameKey() {
		return nameKey;
	}

	public String getColor() {
		return color;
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

	public Long getVersion() {
		return version;
	}
}
