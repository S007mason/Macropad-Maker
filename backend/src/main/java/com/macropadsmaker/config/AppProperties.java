package com.macropadsmaker.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(Jwt jwt, Cad cad, Storage storage, Cors cors) {
    public record Jwt(String secret, int expirationMinutes) {}
    public record Cad(String url, int timeoutSeconds, int maxGenerationsPerMinute) {}
    public record Storage(String path, int tempRetentionHours) {}
    public record Cors(String origins) {}
}
