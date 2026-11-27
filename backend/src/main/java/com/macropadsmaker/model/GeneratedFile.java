package com.macropadsmaker.model;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "generated_files")
public class GeneratedFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "generation_id", nullable = false) private UUID generationId;
    @Column(name = "file_name", nullable = false) private String fileName;
    @Column(name = "content_type", nullable = false) private String contentType;
    @Column(name = "size_bytes", nullable = false) private long sizeBytes;
    @Column(nullable = false, length = 64, columnDefinition = "char(64)") private String sha256;

    public GeneratedFile() {}
    public GeneratedFile(UUID g, String n, String ct, long s, String h) {
        generationId = g; fileName = n; contentType = ct; sizeBytes = s; sha256 = h;
    }
    public UUID getGenerationId() { return generationId; }
    public String getFileName() { return fileName; }
    public String getContentType() { return contentType; }
    public long getSizeBytes() { return sizeBytes; }
}
