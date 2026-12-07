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

	boolean existsByUserIdAndNameKey(UUID userId, String nameKey);

	boolean existsByUserIdAndNameKeyAndIdNot(UUID userId, String nameKey, UUID id);

	/** Returns how many of the ids were the caller's and got deleted. */
	@Modifying
	@Query("delete from Tag t where t.user.id = :userId and t.id in :ids")
	int deleteOwned(UUID userId, Collection<UUID> ids);
}
