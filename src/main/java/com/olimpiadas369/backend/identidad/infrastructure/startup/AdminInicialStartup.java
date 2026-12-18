package com.olimpiadas369.backend.identidad.infrastructure.startup;

import com.olimpiadas369.backend.identidad.application.commandservices.UsuarioCommandService;
import com.olimpiadas369.backend.identidad.domain.model.commands.SeedAdminInicialCommand;
import com.olimpiadas369.backend.identidad.domain.model.valueobjects.Rol;
import com.olimpiadas369.backend.identidad.domain.repositories.UsuarioRepository;
import com.olimpiadas369.backend.shared.application.result.Result;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;

@Component
@EnableConfigurationProperties(AdminInicialSettings.class)
@Slf4j
public class AdminInicialStartup {

    private final UsuarioRepository usuarios;
    private final UsuarioCommandService commands;
    private final AdminInicialSettings settings;

    public AdminInicialStartup(UsuarioRepository usuarios, UsuarioCommandService commands, AdminInicialSettings settings) {
        this.usuarios = usuarios; this.commands = commands; this.settings = settings;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void crearSiNoHayAdmin() {
        if (usuarios.existsByRol(Rol.ADMIN)) return;
        if (settings.correo() == null || settings.correo().isBlank()) {
            log.warn("No hay ningún ADMIN en la BD y ADMIN_CORREO está vacío: nadie podrá administrar el sistema. " +
                    "Define ADMIN_CORREO y ADMIN_PASSWORD y reinicia.");
            return;
        }
        var result = commands.handle(new SeedAdminInicialCommand(settings.nombre(), settings.correo(), settings.password()));
        switch (result) {
            case Result.Success<Long, ?> s -> log.info("Administrador inicial creado (id {}).", s.value());
            case Result.Failure<Long, ?> f -> log.error("No se pudo crear el administrador inicial: {}", f.error());
        }
    }
}
