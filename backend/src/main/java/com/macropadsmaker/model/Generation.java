package com.macropadsmaker.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "generations")
public class Generation {
    @Id private UUID id;
    @Column(name = "owner_id", nullable = false) private Long ownerId;
    @Column(name = "project_id") private Long projectId;
    @Column(name = "configuration_id") private Long configurationId;
    @Column(nullable = false) private String status;
    @Column(name = "storage_path", nullable = false) private String storagePath;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private Map<String, Object> metadata;
    @JdbcTypeCode(SqlTypes.JSON) @Column(columnDefinition = "jsonb") private List<Map<String, Object>> checks;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public void setId(UUID v) { this.id = v; }
    public Long getOwnerId() { return ownerId; }
    public void setOwnerId(Long v) { this.ownerId = v; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long v) { this.projectId = v; }
    public Long getConfigurationId() { return configurationId; }
    public void setConfigurationId(Long v) { this.configurationId = v; }
    public String getStatus() { return status; }
    public void setStatus(String v) { this.status = v; }
    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String v) { this.storagePath = v; }
    public Map<String, Object> getMetadata() { return metadata; }
    public void setMetadata(Map<String, Object> v) { this.metadata = v; }
    public List<Map<String, Object>> getChecks() { return checks; }
    public void setChecks(List<Map<String, Object>> v) { this.checks = v; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
}
