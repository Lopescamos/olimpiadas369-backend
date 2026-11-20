package com.olimpiadas369.backend.identidad.domain.model.aggregates;

import com.olimpiadas369.backend.identidad.domain.model.commands.CreateUsuarioCommand;
import com.olimpiadas369.backend.identidad.domain.model.events.UsuarioCreatedEvent;
import com.olimpiadas369.backend.identidad.domain.model.events.UsuarioDeactivatedEvent;
import com.olimpiadas369.backend.identidad.domain.model.valueobjects.EstadoUsuario;
import com.olimpiadas369.backend.identidad.domain.model.valueobjects.Rol;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class UsuarioTest {

    private Usuario nuevoUsuarioActivo() {
        var command = new CreateUsuarioCommand("Ana Pérez", "ana@example.com", Rol.TUTOR);
        return new Usuario(command, "hashed-password");
    }

    @Test
    void seCreaActivoConElCorreoNormalizado() {
        Usuario u = nuevoUsuarioActivo();
        assertEquals(EstadoUsuario.ACTIVO, u.getEstado());
        assertEquals("ana@example.com", u.getCorreo().value());
        assertEquals("hashed-password", u.getPasswordHash());
    }

    @Test
    void onCreatedRegistraElEventoConElIdYaAsignado() {
        Usuario u = nuevoUsuarioActivo();
        u.setId(42L);
        u.onCreated();

        assertEquals(1, u.domainEvents().size());
        var event = (UsuarioCreatedEvent) u.domainEvents().iterator().next();
        assertEquals(42L, event.usuarioId());
    }

    @Test
    void deactivateMarcaInactivoYRegistraElEvento() {
        Usuario u = nuevoUsuarioActivo();
        u.setId(1L);

        u.deactivate();

        assertEquals(EstadoUsuario.INACTIVO, u.getEstado());
        assertNotNull(u.getDesactivadoEn());
        assertEquals(1, u.domainEvents().size());
        assertInstanceOf(UsuarioDeactivatedEvent.class, u.domainEvents().iterator().next());
    }

    @Test
    void deactivateEsIdempotente_noRegistraUnSegundoEvento() {
        Usuario u = nuevoUsuarioActivo();
        u.setId(1L);

        u.deactivate();
        u.deactivate();

        assertEquals(1, u.domainEvents().size());
    }

    @Test
    void reactivateVuelveAActivoYLimpiaLaFechaDeBaja() {
        Usuario u = nuevoUsuarioActivo();
        u.deactivate();

        u.reactivate();

        assertEquals(EstadoUsuario.ACTIVO, u.getEstado());
        assertNull(u.getDesactivadoEn());
    }

    @Test
    void updateProfileIgnoraValoresNulosOBlancos() {
        Usuario u = nuevoUsuarioActivo();

        u.updateProfile(null, null);
        assertEquals("Ana Pérez", u.getNombreCompleto());
        assertEquals(Rol.TUTOR, u.getRol());

        u.updateProfile("  ", Rol.ADMIN);
        assertEquals("Ana Pérez", u.getNombreCompleto());
        assertEquals(Rol.ADMIN, u.getRol());

        u.updateProfile("Ana P. Gómez", null);
        assertEquals("Ana P. Gómez", u.getNombreCompleto());
        assertEquals(Rol.ADMIN, u.getRol());
    }
}
