package com.olimpiadas369.backend.identidad.application.internal.commandservices;

import com.olimpiadas369.backend.identidad.application.internal.outboundservices.tokens.TokenService;
import com.olimpiadas369.backend.identidad.domain.model.aggregates.Usuario;
import com.olimpiadas369.backend.identidad.domain.model.commands.CreateUsuarioCommand;
import com.olimpiadas369.backend.identidad.domain.model.commands.LoginCommand;
import com.olimpiadas369.backend.identidad.domain.model.valueobjects.Rol;
import com.olimpiadas369.backend.identidad.domain.repositories.UsuarioRepository;
import com.olimpiadas369.backend.identidad.domain.services.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthCommandServiceImplTest {

    @Mock private UsuarioRepository usuarios;
    @Mock private PasswordHasher hasher;
    @Mock private TokenService tokens;

    private AuthCommandServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new AuthCommandServiceImpl(usuarios, hasher, tokens);
    }

    private Usuario usuarioActivo() {
        var command = new CreateUsuarioCommand("Ana Pérez", "ana@example.com", Rol.TUTOR);
        Usuario u = new Usuario(command, "hashed");
        u.setId(1L);
        return u;
    }

    @Test
    void loginExitosoEmiteUnToken() {
        when(usuarios.findByCorreo("ana@example.com")).thenReturn(Optional.of(usuarioActivo()));
        when(hasher.matches("clave", "hashed")).thenReturn(true);
        when(tokens.issue(1L, "ana@example.com", Rol.TUTOR)).thenReturn("jwt-token");

        var result = service.handle(new LoginCommand("ana@example.com", "clave"));

        assertTrue(result.isSuccess());
    }

    @Test
    void loginFallaSiElCorreoNoExiste() {
        when(usuarios.findByCorreo("no-existe@example.com")).thenReturn(Optional.empty());

        var result = service.handle(new LoginCommand("no-existe@example.com", "clave"));

        assertTrue(result.isFailure());
    }

    @Test
    void loginFallaSiElUsuarioEstaDesactivado() {
        Usuario desactivado = usuarioActivo();
        desactivado.deactivate();
        when(usuarios.findByCorreo("ana@example.com")).thenReturn(Optional.of(desactivado));

        var result = service.handle(new LoginCommand("ana@example.com", "clave"));

        assertTrue(result.isFailure());
    }

    @Test
    void loginFallaSiLaContraseñaNoCoincide() {
        when(usuarios.findByCorreo("ana@example.com")).thenReturn(Optional.of(usuarioActivo()));
        when(hasher.matches("mal", "hashed")).thenReturn(false);

        var result = service.handle(new LoginCommand("ana@example.com", "mal"));

        assertTrue(result.isFailure());
    }
}
