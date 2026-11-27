package com.macropadsmaker.model;

import jakarta.persistence.*;
import java.time.OffsetDateTime;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "configurations")
public class ProjectConfig {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "project_id", nullable = false) private Long projectId;
    @Column(nullable = false) private int version;
    @Column(name = "wiring_system", nullable = false) private String wiringSystem;
    @Column(name = "esp32_model_id") private String esp32ModelId;
    @Column(name = "key_count", nullable = false) private int keyCount;
    @JdbcTypeCode(SqlTypes.JSON) @Column(name = "print_params", columnDefinition = "jsonb")
    private Map<String, Object> printParams;
    @JdbcTypeCode(SqlTypes.JSON) @Column(nullable = false, columnDefinition = "jsonb")
    private Map<String, Object> params;
    @Column(name = "created_at", nullable = false) private OffsetDateTime createdAt = OffsetDateTime.now();

    public Long getId() { return id; }
    public Long getProjectId() { return projectId; }
    public void setProjectId(Long v) { this.projectId = v; }
    public int getVersion() { return version; }
    public void setVersion(int v) { this.version = v; }
    public String getWiringSystem() { return wiringSystem; }
    public void setWiringSystem(String v) { this.wiringSystem = v; }
    public String getEsp32ModelId() { return esp32ModelId; }
    public void setEsp32ModelId(String v) { this.esp32ModelId = v; }
    public int getKeyCount() { return keyCount; }
    public void setKeyCount(int v) { this.keyCount = v; }
    public Map<String, Object> getPrintParams() { return printParams; }
    public void setPrintParams(Map<String, Object> v) { this.printParams = v; }
    public Map<String, Object> getParams() { return params; }
    public void setParams(Map<String, Object> v) { this.params = v; }
}
