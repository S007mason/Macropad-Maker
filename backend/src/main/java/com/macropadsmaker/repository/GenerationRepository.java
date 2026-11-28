package com.macropadsmaker.repository;

import com.macropadsmaker.model.Generation;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GenerationRepository extends JpaRepository<Generation, UUID> {
    Optional<Generation> findByIdAndOwnerId(UUID id, Long ownerId);
    List<Generation> findByProjectIdAndOwnerIdOrderByCreatedAtDesc(Long projectId, Long ownerId);
    List<Generation> findByProjectIdIsNullAndCreatedAtBefore(OffsetDateTime before);
    List<Generation> findByProjectId(Long projectId);
}
