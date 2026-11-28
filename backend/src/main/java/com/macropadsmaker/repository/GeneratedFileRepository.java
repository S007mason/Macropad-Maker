package com.macropadsmaker.repository;

import com.macropadsmaker.model.GeneratedFile;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface GeneratedFileRepository extends JpaRepository<GeneratedFile, Long> {
    List<GeneratedFile> findByGenerationId(UUID generationId);
}
