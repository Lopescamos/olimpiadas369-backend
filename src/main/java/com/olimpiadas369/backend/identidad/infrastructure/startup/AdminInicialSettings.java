package com.olimpiadas369.backend.identidad.infrastructure.startup;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.admin-inicial")
public record AdminInicialSettings(String nombre, String correo, String password) {}
