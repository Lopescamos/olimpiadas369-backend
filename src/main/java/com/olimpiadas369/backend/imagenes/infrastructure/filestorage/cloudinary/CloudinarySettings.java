package com.olimpiadas369.backend.imagenes.infrastructure.filestorage.cloudinary;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "cloudinary")
public record CloudinarySettings(String cloudName, String apiKey, String apiSecret, String folder) {}
