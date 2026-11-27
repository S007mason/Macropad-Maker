package com.macropadsmaker.repository;

import com.macropadsmaker.model.ProjectConfig;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectConfigRepository extends JpaRepository<ProjectConfig, Long> {
    Optional<ProjectConfig> findFirstByProjectIdOrderByVersionDesc(Long projectId);
}
