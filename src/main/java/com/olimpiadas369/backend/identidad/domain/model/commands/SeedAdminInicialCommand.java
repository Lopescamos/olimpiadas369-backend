package com.olimpiadas369.backend.identidad.domain.model.commands;

/** Crea el primer ADMIN con contraseña explícita: en una BD vacía nadie puede invitar a nadie. */
public record SeedAdminInicialCommand(String nombreCompleto, String correo, String password) {}
