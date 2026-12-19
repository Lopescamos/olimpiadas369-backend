package com.olimpiadas369.backend.identidad.domain.model.commands;

/** Crea el primer ADMIN con contraseña explícita: sin un ADMIN nadie puede invitar a nadie. */
public record SeedAdminInicialCommand(String nombreCompleto, String correo, String password) {}
