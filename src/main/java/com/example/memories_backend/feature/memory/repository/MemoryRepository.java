package com.example.memories_backend.feature.memory.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;

import com.example.memories_backend.feature.memory.entity.Memory;

public interface MemoryRepository extends JpaRepository<Memory, UUID> {

	// The entity graph loads tags in the same query; without it the list runs one query per memory.
	@EntityGraph(attributePaths = "tags")
	List<Memory> findByUserIdAndHidden(UUID userId, boolean hidden, Sort sort);

	@EntityGraph(attributePaths = "tags")
	List<Memory> findByUserIdAndHiddenAndFavouriteTrue(UUID userId, boolean hidden, Sort sort);

	@EntityGraph(attributePaths = "tags")
	List<Memory> findByUserIdAndHiddenAndMemoryForTimestamp(UUID userId, boolean hidden, LocalDate date, Sort sort);

	@EntityGraph(attributePaths = "tags")
	List<Memory> findByUserIdAndHiddenAndFavouriteTrueAndMemoryForTimestamp(UUID userId, boolean hidden,
			LocalDate date, Sort sort);

	@EntityGraph(attributePaths = "tags")
	Optional<Memory> findWithTagsById(UUID id);

	@EntityGraph(attributePaths = "tags")
	Optional<Memory> findByIdAndUserId(UUID id, UUID userId);

	@EntityGraph(attributePaths = "tags")
	List<Memory> findByUserIdAndHiddenFalseAndMemoryForTimestampIn(UUID userId, Collection<LocalDate> dates,
			Sort sort);

	@Query("select min(m.memoryForTimestamp) from Memory m where m.user.id = :userId and m.hidden = false")
	Optional<LocalDate> findEarliestMemoryDate(UUID userId);

	/** Returns how many of the ids were the caller's and got deleted. */
	@Modifying
	@Query("delete from Memory m where m.user.id = :userId and m.id in :ids")
	int deleteOwned(UUID userId, Collection<UUID> ids);
}
