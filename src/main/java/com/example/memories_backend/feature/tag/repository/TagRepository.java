package com.example.memories_backend.feature.tag.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.example.memories_backend.feature.tag.entity.Tag;

public interface TagRepository extends JpaRepository<Tag, UUID> {

	List<Tag> findByUserIdOrderByServerCreatedAt(UUID userId);

	Optional<Tag> findByIdAndUserId(UUID id, UUID userId);

	List<Tag> findByUserIdAndIdIn(UUID userId, Collection<UUID> ids);

	boolean existsByUserIdAndNameKey(UUID userId, String nameKey);

	boolean existsByUserIdAndNameKeyAndIdNot(UUID userId, String nameKey, UUID id);

	/** Returns the number of non-hidden memories per tag of the caller; tags with none are absent. */
	@Query("select new com.example.memories_backend.feature.tag.repository.TagMemoryCount(t.id, count(m))"
			+ " from Memory m join m.tags t where t.user.id = :userId and m.hidden = false group by t.id")
	List<TagMemoryCount> countMemoriesPerTag(UUID userId);

	@Query("select count(m) from Memory m join m.tags t where t.id = :tagId and m.hidden = false")
	long countMemories(UUID tagId);

	// The bulk delete below skips JPA cascades, and H2 tables have no ON DELETE CASCADE.
	@Modifying
	@Query(value = "delete from memory_tags where tag_id in"
			+ " (select id from tags where user_id = :userId and id in (:ids))", nativeQuery = true)
	void unlinkOwnedFromMemories(UUID userId, Collection<UUID> ids);

	/** Returns how many of the ids were the caller's and got deleted. */
	@Modifying
	@Query("delete from Tag t where t.user.id = :userId and t.id in :ids")
	int deleteOwned(UUID userId, Collection<UUID> ids);
}
