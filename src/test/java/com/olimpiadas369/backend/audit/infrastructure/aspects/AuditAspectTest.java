package com.olimpiadas369.backend.audit.infrastructure.aspects;

import com.olimpiadas369.backend.audit.application.internal.commandservices.AuditoriaAccionService;
import com.olimpiadas369.backend.fixtures.application.internal.commandservices.CreateCosaCommand;
import com.olimpiadas369.backend.fixtures.application.internal.commandservices.FallidoCommand;
import com.olimpiadas369.backend.fixtures.application.internal.commandservices.FixtureCommandServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.aop.aspectj.annotation.AspectJProxyFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;

/**
 * Verifica, sin levantar todo el contexto de Spring, que AuditAspect realmente intercepta
 * los *CommandServiceImpl.handle(..Command) — que es lo que pedía el pendiente de este BC
 * ("verificar que el aspecto AOP efectivamente intercepta los comandos esperados").
 * Teje el aspecto con AspectJProxyFactory alrededor de un command service fixture que tiene
 * exactamente la misma forma (paquete *.application.internal.commandservices, clase
 * *CommandServiceImpl, método handle(..Command)) que cualquier command service real del
 * proyecto.
 */
@ExtendWith(MockitoExtension.class)
class AuditAspectTest {

    @Mock private AuditoriaAccionService auditoria;

    private FixtureCommandServiceImpl pesado() {
        AspectJProxyFactory factory = new AspectJProxyFactory(new FixtureCommandServiceImpl());
        factory.addAspect(new AuditAspect(auditoria));
        return factory.getProxy();
    }

    @Test
    void interceptaUnHandleExitosoYRegistraLaAccionConElIdDelResultado() {
        var proxy = pesado();

        proxy.handle(new CreateCosaCommand("algo"));

        verify(auditoria).registrar(null, "CreateCosaCommand", "Cosa", 42L, null);
    }

    @Test
    void siElResultadoEsFailureSeRegistraSinEntidadId() {
        var proxy = pesado();

        proxy.handle(new FallidoCommand("porque sí"));

        verify(auditoria).registrar(null, "FallidoCommand", "Fallido", null, null);
    }

    @BeforeEach
    void limpiaSecurityContext() {
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
    }
}
