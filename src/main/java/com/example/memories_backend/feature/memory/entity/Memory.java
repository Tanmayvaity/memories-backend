package com.example.memories_backend.feature.memory.entity;

import java.time.Instant;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import com.example.memories_backend.feature.tag.entity.Tag;
import com.example.memories_backend.feature.user.entity.User;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "memories")
public class Memory {

	// Client-generated, so a retried create finds the same row.
	@Id
	@Column(name = "id", nullable = false, updatable = false)
	private UUID id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false, updatable = false)
	private User user;

	@Column(name = "title", nullable = false, length = 200)
	private String title;

	@Column(name = "content", nullable = false, columnDefinition = "text")
	private String content;

	@Column(name = "hidden", nullable = false)
	private boolean hidden;

	@Column(name = "favourite", nullable = false)
	private boolean favourite;

	@Column(name = "memory_for_timestamp", nullable = false)
	private LocalDate memoryForTimestamp;

	@Column(name = "latitude")
	private Double latitude;

	@Column(name = "longitude")
	private Double longitude;

	@Column(name = "local_created_at", nullable = false)
	private Instant localCreatedAt;

	@Column(name = "local_updated_at", nullable = false)
	private Instant localUpdatedAt;

	@Column(name = "server_created_at", nullable = false, updatable = false)
	private Instant serverCreatedAt;

	@Column(name = "server_updated_at", nullable = false)
	private Instant serverUpdatedAt;

	// No cascade: a cascaded REMOVE would delete the tags themselves, not just the links.
	@ManyToMany(fetch = FetchType.LAZY)
	@JoinTable(name = "memory_tags",
			joinColumns = @JoinColumn(name = "memory_id"),
			inverseJoinColumns = @JoinColumn(name = "tag_id"))
	private Set<Tag> tags = new HashSet<>();

	// Null marks a new entity for save(); must stay a wrapper type.
	@Version
	@Column(name = "version", nullable = false)
	private Long version;

	/** Required by JPA. */
	protected Memory() {
	}

	public Memory(UUID id, User user, String title, String content, boolean hidden, boolean favourite,
			LocalDate memoryForTimestamp, Double latitude, Double longitude, Instant localCreatedAt,
			Instant localUpdatedAt, Set<Tag> tags) {
		this.id = id;
		this.user = user;
		this.title = title;
		this.content = content;
		this.hidden = hidden;
		this.favourite = favourite;
		this.memoryForTimestamp = memoryForTimestamp;
		this.latitude = latitude;
		this.longitude = longitude;
		this.localCreatedAt = localCreatedAt;
		this.localUpdatedAt = localUpdatedAt;
		this.tags.addAll(tags);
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

	public void setTitle(String title) {
		this.title = title;
	}

	public void setContent(String content) {
		this.content = content;
	}

	public void setHidden(boolean hidden) {
		this.hidden = hidden;
	}

	public void setFavourite(boolean favourite) {
		this.favourite = favourite;
	}

	public void setMemoryForTimestamp(LocalDate memoryForTimestamp) {
		this.memoryForTimestamp = memoryForTimestamp;
	}

	public void setLatitude(Double latitude) {
		this.latitude = latitude;
	}

	public void setLongitude(Double longitude) {
		this.longitude = longitude;
	}

	public void setLocalUpdatedAt(Instant localUpdatedAt) {
		this.localUpdatedAt = localUpdatedAt;
	}

	public void setTags(Set<Tag> tags) {
		this.tags.clear(); // mutate, don't replace: Hibernate tracks this collection
		this.tags.addAll(tags);
	}

	public UUID getId() {
		return id;
	}

	public User getUser() {
		return user;
	}

	public String getTitle() {
		return title;
	}

	public String getContent() {
		return content;
	}

	public boolean isHidden() {
		return hidden;
	}

	public boolean isFavourite() {
		return favourite;
	}

	public LocalDate getMemoryForTimestamp() {
		return memoryForTimestamp;
	}

	public Double getLatitude() {
		return latitude;
	}

	public Double getLongitude() {
		return longitude;
	}

	public Instant getLocalCreatedAt() {
		return localCreatedAt;
	}

	public Instant getLocalUpdatedAt() {
		return localUpdatedAt;
	}

	public Set<Tag> getTags() {
		return tags;
	}

	public Long getVersion() {
		return version;
	}
}
