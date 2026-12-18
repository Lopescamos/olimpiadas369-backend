package com.olimpiadas369.backend.registro.application.internal.commandservices;

import com.olimpiadas369.backend.registro.application.commandservices.ClaveRespuestasCommandService;
import com.olimpiadas369.backend.registro.domain.model.aggregates.Bloque;
import com.olimpiadas369.backend.registro.domain.model.aggregates.ClaveCorreccion;
import com.olimpiadas369.backend.registro.domain.model.aggregates.ClaveRespuestas;
import com.olimpiadas369.backend.registro.domain.model.aggregates.Registro;
import com.olimpiadas369.backend.registro.domain.model.aggregates.RespuestaAlumno;
import com.olimpiadas369.backend.registro.domain.model.commands.AplicarClaveCorreccionCommand;
import com.olimpiadas369.backend.registro.domain.model.commands.CreateClaveRespuestasCommand;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.Nivel;
import com.olimpiadas369.backend.registro.domain.model.valueobjects.TipoCorreccionClave;
import com.olimpiadas369.backend.registro.domain.repositories.*;
import com.olimpiadas369.backend.shared.application.result.ApplicationError;
import com.olimpiadas369.backend.shared.application.result.Result;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClaveRespuestasCommandServiceImpl implements ClaveRespuestasCommandService {

    private static final int TOTAL_PREGUNTAS = 20;

    private final ClaveRespuestasRepository claves;
    private final ClaveCorreccionRepository correcciones;
    private final RegistroRepository registros;
    private final RespuestaAlumnoRepository respuestas;
    private final BloqueRepository bloques;

    public ClaveRespuestasCommandServiceImpl(ClaveRespuestasRepository claves,
                                             ClaveCorreccionRepository correcciones,
                                             RegistroRepository registros,
                                             RespuestaAlumnoRepository respuestas,
                                             BloqueRepository bloques) {
        this.claves = claves; this.correcciones = correcciones;
        this.registros = registros; this.respuestas = respuestas;
        this.bloques = bloques;
    }

    @Override
    public Result<Long, ApplicationError> handle(CreateClaveRespuestasCommand c) {
        if (c.nivel() == Nivel.INICIAL)
            return Result.failure(ApplicationError.businessRuleViolation("ClaveRespuestas", "Nivel INICIAL has no answer key"));
        long preguntasValidas = c.detalles().stream().map(d -> d.getNumeroPregunta())
                .filter(n -> n >= 1 && n <= TOTAL_PREGUNTAS).distinct().count();
        if (c.detalles().size() != TOTAL_PREGUNTAS || preguntasValidas != TOTAL_PREGUNTAS)
            return Result.failure(ApplicationError.validationError("detalles",
                    "The answer key must have exactly one answer for each question from 1 to " + TOTAL_PREGUNTAS));
        if (claves.existsByScope(c.curso(), c.nivel(), c.grado()))
            return Result.failure(ApplicationError.conflict("ClaveRespuestas",
                    "An answer key already exists for scope (curso=%s, nivel=%s, grado=%s)".formatted(c.curso(), c.nivel(), c.grado())));
        try { return Result.success(claves.save(new ClaveRespuestas(c)).getId()); }
        catch (Exception e) { return Result.failure(ApplicationError.unexpected("create-clave-respuestas", e.getMessage())); }
    }

    @Override @Transactional
    public Result<Long, ApplicationError> handle(AplicarClaveCorreccionCommand c) {
        var clave = claves.findById(c.claveRespuestasId());
        if (clave.isEmpty()) return Result.failure(ApplicationError.notFound("ClaveRespuestas", c.claveRespuestasId().toString()));

        ClaveRespuestas cr = clave.get();
        var detalle = cr.getDetalles().stream()
                .filter(d -> d.getNumeroPregunta().equals(c.numeroPregunta()))
                .findFirst();
        if (detalle.isEmpty()) return Result.failure(ApplicationError.notFound("Pregunta", c.numeroPregunta().toString()));

        try {
            ClaveCorreccion correccion = new ClaveCorreccion(c, detalle.get().getOpcionCorrecta());

            if (c.tipo() == TipoCorreccionClave.ERROR_REGISTRO) {
                // Caso A: corregir opción + recalcular fichas confirmadas
                detalle.get().setOpcionCorrecta(c.opcionNueva());
                cr.bumpVersion();
                claves.save(cr);
                int recalculadas = recalcularFichas(cr, c);
                correccion.registrarFichasRecalculadas(recalculadas);
            } else {
                // Caso B: no toca la clave, suma +1 a todos para esa pregunta
                int sumadas = sumarUnPuntoATodos(cr);
                correccion.registrarFichasRecalculadas(sumadas);
            }

            return Result.success(correcciones.save(correccion).getId());
        } catch (Exception e) {
            return Result.failure(ApplicationError.unexpected("aplicar-correccion-clave", e.getMessage()));
        }
    }

    /**
     * Caso A: recorre las fichas confirmadas de ese curso+nivel+grado en cualquier sede y
     * re-evalúa la respuesta a la pregunta corregida contra la opción nueva. Las respuestas
     * en blanco (sin opción marcada) se saltan — quedan neutrales sin importar la corrección.
     */
    private int recalcularFichas(ClaveRespuestas cr, AplicarClaveCorreccionCommand c) {
        int recalculadas = 0;
        for (Bloque bloque : bloques.findByScope(cr.getCurso(), cr.getNivel(), cr.getGrado())) {
            for (Registro registro : registros.findConfirmadosByBloqueId(bloque.getId())) {
                var respuesta = respuestas.findByRegistroId(registro.getId()).stream()
                        .filter(r -> r.getNumeroPregunta().equals(c.numeroPregunta()))
                        .findFirst();
                if (respuesta.isEmpty() || respuesta.get().getOpcionMarcada() == null) continue;

                RespuestaAlumno r = respuesta.get();
                boolean eraCorrecta = Boolean.TRUE.equals(r.getEsCorrecta());
                boolean esCorrectaAhora = r.getOpcionMarcada().name().equals(c.opcionNueva());
                if (eraCorrecta == esCorrectaAhora) continue;

                r.corregir(r.getOpcionMarcada(), esCorrectaAhora);
                respuestas.save(r);
                registro.ajustarPorCorreccionClave(eraCorrecta, esCorrectaAhora);
                registros.save(registro);
                recalculadas++;
            }
        }
        return recalculadas;
    }

    /**
     * Caso B: pregunta mal planteada — no se toca la clave, se suma +1 a todas las fichas
     * confirmadas de ese curso+nivel+grado (en cualquier sede), sin volver a calificar nada.
     */
    private int sumarUnPuntoATodos(ClaveRespuestas cr) {
        int sumadas = 0;
        for (Bloque bloque : bloques.findByScope(cr.getCurso(), cr.getNivel(), cr.getGrado())) {
            for (Registro registro : registros.findConfirmadosByBloqueId(bloque.getId())) {
                registro.aplicarBonificacionPreguntaAnulada(1);
                registros.save(registro);
                sumadas++;
            }
        }
        return sumadas;
    }
}
