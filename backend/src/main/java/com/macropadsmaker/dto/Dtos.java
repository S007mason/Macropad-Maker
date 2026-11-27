package com.macropadsmaker.dto;

import jakarta.validation.constraints.*;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class Dtos {
    private Dtos() {}

    public record RegisterRequest(@Email @NotBlank @Size(max = 190) String email,
                                  @NotBlank @Size(min = 2, max = 80) String displayName,
                                  @NotBlank @Size(min = 10, max = 100) String password) {}
    public record LoginRequest(@NotBlank String email, @NotBlank String password) {}
    public record AuthResponse(String token, UserInfo user) {}
    public record UserInfo(Long id, String email, String displayName) {}

    public record ProjectRequest(@NotBlank @Size(max = 80) String name,
                                 @Size(max = 500) String description,
                                 @NotNull Map<String, Object> params) {}
    public record ProjectSummary(Long id, String name, String description, int version,
                                 OffsetDateTime updatedAt) {}
    public record ProjectDetail(Long id, String name, String description, int version,
                                OffsetDateTime updatedAt, Map<String, Object> params) {}

    public record GenerateRequest(Long projectId, @NotNull Map<String, Object> params) {}
    public record FileInfo(String name, String contentType, long size, String url) {}
    public record GenerationResponse(UUID id, boolean ok, List<Map<String, Object>> checks,
                                     Map<String, Object> meta, List<FileInfo> files) {}
}
