package com.olimpiadas369.backend.registro.interfaces.rest.transform;

import com.olimpiadas369.backend.registro.domain.model.aggregates.ClaveCorreccion;
import com.olimpiadas369.backend.registro.domain.model.aggregates.ClaveRespuestas;
import com.olimpiadas369.backend.registro.domain.model.commands.AplicarClaveCorreccionCommand;
import com.olimpiadas369.backend.registro.domain.model.commands.CreateClaveRespuestasCommand;
import com.olimpiadas369.backend.registro.domain.model.entities.ClaveRespuestaDetalle;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.TipoCorreccionClave;
import com.olimpiadas369.backend.registro.interfaces.rest.resources.*;

import java.util.Comparator;

public final class ClaveTransforms {
    private ClaveTransforms() {}
    public static CreateClaveRespuestasCommand toCommandFromResource(CreateClaveRespuestasResource r, Long usuarioId) {
        return new CreateClaveRespuestasCommand(r.curso(), r.nivel(), r.grado(), r.detalles().stream()
                .map(d -> new ClaveRespuestaDetalle(d.numeroPregunta(), d.opcionCorrecta().name())).toList(), usuarioId);
    }
    public static AplicarClaveCorreccionCommand toCommandFromResource(Long claveId, CorregirClaveResource r, Long usuarioId) {
        return new AplicarClaveCorreccionCommand(claveId, TipoCorreccionClave.ERROR_REGISTRO,
                r.numeroPregunta(), r.opcionNueva().name(), r.motivo(), usuarioId);
    }
    public static AplicarClaveCorreccionCommand toCommandFromResource(Long claveId, PreguntaInvalidaResource r, Long usuarioId) {
        return new AplicarClaveCorreccionCommand(claveId, TipoCorreccionClave.PREGUNTA_MAL_PLANTEADA,
                r.numeroPregunta(), null, r.motivo(), usuarioId);
    }
    public static ClaveRespuestasResource toResourceFromEntity(ClaveRespuestas c) {
        return new ClaveRespuestasResource(c.getId(), c.getCurso(), c.getNivel(), c.getGrado(), c.getVersion(),
                c.getDetalles().stream().sorted(Comparator.comparing(ClaveRespuestaDetalle::getNumeroPregunta))
                        .map(d -> new ClaveRespuestasResource.DetalleResource(d.getNumeroPregunta(), d.getOpcionCorrecta())).toList());
    }
    public static ClaveCorreccionResource toResourceFromEntity(ClaveCorreccion c) {
        return new ClaveCorreccionResource(c.getId(), c.getTipo(), c.getNumeroPregunta(), c.getOpcionAnterior(),
                c.getOpcionNueva(), c.getMotivo(), c.getAplicadoPorId(), c.getFichasRecalculadas());
    }
}
