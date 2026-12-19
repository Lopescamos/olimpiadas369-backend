package com.olimpiadas369.backend.identidad.application.internal.commandservices;

import com.olimpiadas369.backend.identidad.application.internal.emails.InvitationEmailComposer;
import com.olimpiadas369.backend.identidad.application.internal.outboundservices.mail.InvitationMailSender;
import com.olimpiadas369.backend.identidad.application.internal.outboundservices.mail.InvitationMessage;
import com.olimpiadas369.backend.identidad.domain.model.aggregates.Usuario;
import com.olimpiadas369.backend.identidad.domain.model.aggregates.UsuarioSede;
import com.olimpiadas369.backend.identidad.domain.model.commands.*;
import com.olimpiadas369.backend.identidad.domain.model.valueobjects.Rol;
import com.olimpiadas369.backend.identidad.domain.repositories.UsuarioRepository;
import com.olimpiadas369.backend.identidad.domain.repositories.UsuarioSedeRepository;
import com.olimpiadas369.backend.identidad.domain.services.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class UsuarioCommandServiceImplTest {

    @Mock private UsuarioRepository usuarioRepository;
    @Mock private UsuarioSedeRepository usuarioSedeRepository;
    @Mock private PasswordHasher passwordHasher;
    @Mock private InvitationEmailComposer composer;
    @Mock private InvitationMailSender mailSender;

    private UsuarioCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new UsuarioCommandServiceImpl(usuarioRepository, usuarioSedeRepository,
                passwordHasher, composer, mailSender);
    }

    @Test
    void creaUsuarioYEnviaElCorreoDeInvitacion() {
        var command = new CreateUsuarioCommand("Ana Pérez", "ana@example.com", Rol.TUTOR);
        when(usuarioRepository.existsByCorreo("ana@example.com")).thenReturn(false);
        when(passwordHasher.hash(any())).thenReturn("hashed");
        when(usuarioRepository.save(any())).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            if (u.getId() == null) u.setId(1L);
            return u;
        });
        when(composer.compose(any(), any(), any())).thenReturn(new InvitationMessage("ana@example.com", "s", "b"));

        var result = service.handle(command);

        assertTrue(result.isSuccess());
        assertEquals(1L, result.getOrElse(-1L));
        verify(mailSender).send(any());
        verify(usuarioRepository, times(2)).save(any());
    }

    @Test
    void noCreaUnUsuarioConCorreoYaRegistrado() {
        var command = new CreateUsuarioCommand("Ana Pérez", "ana@example.com", Rol.TUTOR);
        when(usuarioRepository.existsByCorreo("ana@example.com")).thenReturn(true);

        var result = service.handle(command);

        assertTrue(result.isFailure());
        verify(usuarioRepository, never()).save(any());
        verify(mailSender, never()).send(any());
    }

    @Test
    void elAdminInicialSeCreaConLaContrasenaIndicadaYSinEnviarCorreo() {
        when(usuarioRepository.existsByRol(Rol.ADMIN)).thenReturn(false);
        when(passwordHasher.hash("clave-segura")).thenReturn("hashed");
        when(usuarioRepository.save(any())).thenAnswer(inv -> {
            Usuario u = inv.getArgument(0);
            assertEquals(Rol.ADMIN, u.getRol());
            assertEquals("hashed", u.getPasswordHash());
            u.setId(1L);
            return u;
        });

        var result = service.handle(new SeedAdminInicialCommand("Admin", "admin@example.com", "clave-segura"));

        assertTrue(result.isSuccess());
        verify(mailSender, never()).send(any());
    }

    @Test
    void elAdminInicialNoSeCreaSiYaHayUnAdminOLaContrasenaEsCorta() {
        when(usuarioRepository.existsByRol(Rol.ADMIN)).thenReturn(true, false);

        assertTrue(service.handle(new SeedAdminInicialCommand("Admin", "admin@example.com", "clave-segura")).isFailure());
        assertTrue(service.handle(new SeedAdminInicialCommand("Admin", "admin@example.com", "corta")).isFailure());

        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void deactivateFallaSiElUsuarioNoExiste() {
        when(usuarioRepository.findById(99L)).thenReturn(Optional.empty());

        var result = service.handle(new DeactivateUsuarioCommand(99L));

        assertTrue(result.isFailure());
    }

    @Test
    void assignUsuarioToSedeReactivaElVinculoExistenteEnLugarDeDuplicar() {
        Usuario usuario = new Usuario();
        usuario.setId(5L);
        when(usuarioRepository.findById(5L)).thenReturn(Optional.of(usuario));

        UsuarioSede existente = new UsuarioSede(5L, 10L);
        existente.setId(7L);
        existente.deactivate();
        when(usuarioSedeRepository.findByUsuarioIdAndSedeId(5L, 10L)).thenReturn(Optional.of(existente));
        when(usuarioSedeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        var result = service.handle(new AssignUsuarioToSedeCommand(5L, 10L));

        assertTrue(result.isSuccess());
        UsuarioSede devuelto = result.toOptional().orElseThrow();
        assertEquals(7L, devuelto.getId());
        assertTrue(devuelto.getActivoEnSede());
        verify(usuarioSedeRepository, never()).save(argThat(us -> us != existente));
    }
}
